#!/usr/bin/env node
'use strict';

/**
 * generate-kotlin.js
 *
 * Reads shared/app-schema.json and generates:
 *   - Enums.kt          (all enum classes)
 *   - *Entity.kt         (all 13 Room entity data classes)
 *
 * Usage:
 *   node scripts/generate-kotlin.js               # validate (diff check)
 *   node scripts/generate-kotlin.js --generate     # write / overwrite files
 *   node scripts/generate-kotlin.js --dry-run      # print generated output
 */

const fs   = require('fs');
const path = require('path');

// ─── Configuration ────────────────────────────────────────────

const ROOT    = path.resolve(__dirname, '..');
const SCHEMA  = path.join(ROOT, 'shared', 'app-schema.json');
const ENT_DIR = path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'lpginventory', 'data', 'entity');
const MOD_DIR = path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'lpginventory', 'data', 'model');

const ENT_PKG = 'com.lpginventory.data.entity';
const MOD_PKG = 'com.lpginventory.data.model';

// ─── Helpers ──────────────────────────────────────────────────

/** snake_case → camelCase */
const snakeToCamel = s => s.replace(/_([a-z])/g, (_, c) => c.toUpperCase());

/** snake_case → PascalCase */
const snakeToPascal = s => s.replace(/(^|_)([a-z])/g, (_, __, c) => c.toUpperCase());

/** Basic English singularization (covers all our table names) */
function singularize(word) {
  if (word.endsWith('ies'))                         return word.slice(0, -3) + 'y';
  if (/ses$|xes$|zes$/.test(word))                  return word.slice(0, -2);
  if (word.endsWith('ss'))                           return word;
  if (word.endsWith('s'))                            return word.slice(0, -1);
  return word;
}

/** Table name → entity class name: "tank_types" → "TankTypeEntity" */
const tableToClass = name => singularize(snakeToPascal(name)) + 'Entity';

/** Is this type name one of our schema enums? */
const isEnum = (type, enums) => type in enums;

/** Kotlin-side default value expression */
function kotlinDefault(field, type) {
  if (field.default === undefined) return null;
  if (type === 'Boolean')                return field.default ? 'true' : 'false';
  if (type === 'Int' || type === 'Double') return String(field.default);
  return `${type}.${field.default}`;           // enum default
}

/** Room @ColumnInfo defaultValue string */
function roomDefault(field, type) {
  if (field.default === undefined) return null;
  if (type === 'Boolean')                return field.default ? '"1"' : '"0"';
  if (type === 'Int' || type === 'Double') return `"${field.default}"`;
  return `"${field.default}"`;                 // enum stored as string
}

// ─── Load schema ──────────────────────────────────────────────

const schema   = JSON.parse(fs.readFileSync(SCHEMA, 'utf8'));
const enums    = schema.enums;
const entities = schema.entities;

// Pre-build table → class map for FK resolution
const classMap = {};
for (const ent of Object.values(entities)) {
  classMap[ent.tableName] = tableToClass(ent.tableName);
}

// ─── Enum generation ──────────────────────────────────────────

function genEnums() {
  const L = [`package ${MOD_PKG}`, ''];
  const names = Object.keys(enums);
  names.forEach((name, i) => {
    L.push(`enum class ${name} {`);
    L.push(`    ${enums[name].values.join(',\n    ')}`);
    L.push('}');
    if (i < names.length - 1) L.push('');
  });
  L.push('');
  return L.join('\n');
}

// ─── Entity generation ────────────────────────────────────────

function genEntity(key) {
  const ent    = entities[key];
  const table  = ent.tableName;
  const cls    = tableToClass(table);
  const fields = Object.entries(ent.fields);

  // ── Foreign keys ──
  const fks = [];
  for (const [name, f] of fields) {
    if (!f.fk) continue;
    const [tbl, col] = f.fk.split('.');
    fks.push({
      col:          name,
      targetEntity: classMap[tbl],
      targetCol:    col,
      nullable:     !!f.nullable,
      onDelete:     f.fkOnDelete || (f.nullable ? 'SET_NULL' : 'RESTRICT'),
    });
  }

  // ── Indices: entity-level first, then auto-generated from unique/FK ──
  const indices  = [];
  const seenCols = new Set();

  // Composite / explicit indices from schema
  if (ent.indices) {
    for (const idx of ent.indices) {
      indices.push({ columns: idx.columns, unique: !!idx.unique });
      if (idx.columns.length === 1) seenCols.add(idx.columns[0]);
    }
  }

  // Auto-generate single-column indices for unique / FK fields
  for (const [name, f] of fields) {
    if (f.pk || seenCols.has(name)) continue;
    if (f.unique) {
      indices.push({ columns: [name], unique: true });
      seenCols.add(name);
    } else if (f.fk) {
      indices.push({ columns: [name], unique: false });
      seenCols.add(name);
    }
  }

  // ── Imports ──
  const enumImports = new Set();
  for (const [, f] of fields) {
    if (isEnum(f.type, enums)) enumImports.add(f.type);
  }

  const roomImports = new Set(['Entity', 'PrimaryKey', 'ColumnInfo']);
  if (indices.length > 0) roomImports.add('Index');
  if (fks.length > 0)     roomImports.add('ForeignKey');

  // ── Build file lines ──
  const L = [];

  // Package
  L.push(`package ${ENT_PKG}`);
  L.push('');

  // Imports — Room first, then model enums (alphabetical)
  [...roomImports].sort().forEach(i => L.push(`import androidx.room.${i}`));
  [...enumImports].sort().forEach(e => L.push(`import ${MOD_PKG}.${e}`));
  L.push('');

  // Immutable-table doc comment
  if (ent.mutable === false) {
    L.push('/**');
    L.push(' * IMMUTABLE TABLE.');
    L.push(' * The DAO for this entity exposes ONLY @Insert and @Query.');
    L.push(' * No @Update. No @Delete. This is enforced by design.');
    L.push(' */');
  }

  // @Entity annotation
  const hasExtra = indices.length > 0 || fks.length > 0;
  if (!hasExtra) {
    L.push(`@Entity(tableName = "${table}")`);
  } else {
    L.push('@Entity(');
    L.push(`    tableName = "${table}",`);

    if (indices.length > 0) {
      L.push('    indices = [');
      indices.forEach((idx, i) => {
        const cols   = idx.columns.map(c => `"${c}"`).join(', ');
        const uq     = idx.unique ? ', unique = true' : '';
        const comma  = i < indices.length - 1 ? ',' : '';
        L.push(`        Index(value = [${cols}]${uq})${comma}`);
      });
      L.push(`    ]${fks.length > 0 ? ',' : ''}`);
    }

    if (fks.length > 0) {
      L.push('    foreignKeys = [');
      fks.forEach((fk, i) => {
        const comma = i < fks.length - 1 ? ',' : '';
        L.push('        ForeignKey(');
        L.push(`            entity = ${fk.targetEntity}::class,`);
        L.push(`            parentColumns = ["${fk.targetCol}"],`);
        L.push(`            childColumns = ["${fk.col}"],`);
        L.push(`            onDelete = ForeignKey.${fk.onDelete}`);
        L.push(`        )${comma}`);
      });
      L.push('    ]');
    }

    L.push(')');
  }

  // Data class
  const hasByteArray = fields.some(([, f]) => f.type === 'ByteArray');
  L.push(`data class ${cls}(`);

  fields.forEach(([name, f], i) => {
    const camel    = snakeToCamel(name);
    const type     = f.type;
    const nullable = !!f.nullable;
    const pk       = !!f.pk;
    const def      = kotlinDefault(f, type);
    const rDef     = roomDefault(f, type);
    const comma    = i < fields.length - 1 ? ',' : '';

    // Annotation
    if (pk) {
      L.push('    @PrimaryKey');
    } else if (rDef !== null) {
      L.push(`    @ColumnInfo(name = "${name}", defaultValue = ${rDef})`);
    } else {
      L.push(`    @ColumnInfo(name = "${name}")`);
    }

    // Type + default value
    let typeStr = type + (nullable ? '?' : '');
    let val = '';
    if (nullable) val = def !== null ? ` = ${def}` : ' = null';
    else if (def !== null) val = ` = ${def}`;

    L.push(`    val ${camel}: ${typeStr}${val}${comma}`);

    // Blank line between fields (not after last)
    if (i < fields.length - 1) L.push('');
  });

  // ByteArray needs custom equals/hashCode
  if (hasByteArray) {
    L.push(') {');
    L.push('    override fun equals(other: Any?): Boolean {');
    L.push('        if (this === other) return true');
    L.push(`        if (other !is ${cls}) return false`);
    L.push('        return id == other.id');
    L.push('    }');
    L.push('');
    L.push('    override fun hashCode(): Int = id.hashCode()');
    L.push('}');
  } else {
    L.push(')');
  }
  L.push('');

  return L.join('\n');
}

// ─── Main ─────────────────────────────────────────────────────

const args = process.argv.slice(2);
const mode = args.includes('--generate') ? 'generate'
           : args.includes('--dry-run')  ? 'dry-run'
           : 'validate';

console.log('');
console.log('  LPG Inventory — Kotlin Code Generator');
console.log(`  Mode:   ${mode}`);
console.log('  Schema: shared/app-schema.json');
console.log('');

// Build all file contents
const files = {};
files[path.join(MOD_DIR, 'Enums.kt')] = genEnums();
for (const key of Object.keys(entities)) {
  const cls = tableToClass(entities[key].tableName);
  files[path.join(ENT_DIR, `${cls}.kt`)] = genEntity(key);
}

let drift = 0;
let wrote = 0;
const total = Object.keys(files).length;

for (const [fp, content] of Object.entries(files)) {
  const rel    = path.relative(ROOT, fp).replace(/\\/g, '/');
  const exists = fs.existsSync(fp);

  if (mode === 'dry-run') {
    const rule = '─'.repeat(Math.max(0, 60 - rel.length));
    console.log(`── ${rel} ${rule}──`);
    console.log(content);
    continue;
  }

  if (mode === 'validate') {
    if (!exists) {
      console.log(`  MISSING  ${rel}`);
      drift++;
      continue;
    }
    const existing  = fs.readFileSync(fp, 'utf8').replace(/\r\n/g, '\n');
    const generated = content.replace(/\r\n/g, '\n');
    if (existing.trim() === generated.trim()) {
      console.log(`  OK       ${rel}`);
    } else {
      console.log(`  DRIFT    ${rel}`);
      drift++;
    }
    continue;
  }

  // generate mode
  fs.mkdirSync(path.dirname(fp), { recursive: true });
  fs.writeFileSync(fp, content, 'utf8');
  console.log(`  ${exists ? 'UPDATED' : 'CREATED'}  ${rel}`);
  wrote++;
}

console.log('');

if (mode === 'validate') {
  if (drift === 0) {
    console.log(`  All ${total} files match the schema.`);
  } else {
    console.log(`  ${drift} of ${total} file(s) have drifted from the schema.`);
    console.log('  Run: node scripts/generate-kotlin.js --generate');
  }
  console.log('');
  process.exit(drift > 0 ? 1 : 0);
} else if (mode === 'generate') {
  console.log(`  ${wrote} file(s) written.`);
  console.log('');
}
