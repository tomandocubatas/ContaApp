/* Inventory only: parses source, never calls the server. */
const fs = require('node:fs');
const path = require('node:path');

const backend = path.resolve(process.argv[2] || '../contmovapp/backend');
const ts = require(require.resolve('typescript', { paths: [backend] }));
const output = path.resolve(process.argv[3] || 'docs/inventario-api.csv');
const cache = new Map();
function parse(file) {
  if (cache.has(file)) return cache.get(file);
  const source = ts.createSourceFile(file, fs.readFileSync(file, 'utf8'), ts.ScriptTarget.Latest, true);
  const imports = new Map();
  const exports = new Map();
  const routes = [];
  const mounts = [];
  const literal = node => node && ts.isStringLiteralLike(node) ? node.text : null;
  for (const statement of source.statements) {
    if (ts.isImportDeclaration(statement) && statement.importClause) {
      const specifier = literal(statement.moduleSpecifier);
      if (!specifier?.startsWith('.')) continue;
      const target = path.resolve(path.dirname(file), specifier.replace(/\.js$/, '.ts'));
      const clause = statement.importClause;
      if (clause.name) imports.set(clause.name.text, { target, exported: 'default' });
      if (clause.namedBindings && ts.isNamedImports(clause.namedBindings)) {
        for (const item of clause.namedBindings.elements) {
          imports.set(item.name.text, { target, exported: (item.propertyName || item.name).text });
        }
      }
    }
    if (ts.isExportAssignment(statement) && ts.isIdentifier(statement.expression)) {
      exports.set('default', statement.expression.text);
    }
    if (ts.isExportDeclaration(statement) && statement.exportClause && ts.isNamedExports(statement.exportClause)) {
      for (const item of statement.exportClause.elements) exports.set(item.name.text, (item.propertyName || item.name).text);
    }
    if (ts.isVariableStatement(statement) && statement.modifiers?.some(m => m.kind === ts.SyntaxKind.ExportKeyword)) {
      for (const item of statement.declarationList.declarations) if (ts.isIdentifier(item.name)) exports.set(item.name.text, item.name.text);
    }
    if (!ts.isExpressionStatement(statement) || !ts.isCallExpression(statement.expression)) continue;
    const call = statement.expression;
    if (!ts.isPropertyAccessExpression(call.expression) || !ts.isIdentifier(call.expression.expression)) continue;
    const receiver = call.expression.expression.text;
    const method = call.expression.name.text;
    const route = literal(call.arguments[0]);
    if (route === null) continue;
    const line = source.getLineAndCharacterOfPosition(call.getStart(source)).line + 1;
    if (['get', 'post', 'put', 'patch', 'delete', 'head', 'options', 'all'].includes(method)) {
      routes.push({ receiver, method: method.toUpperCase(), route, line, handler: call.arguments.at(-1)?.getText(source).replace(/\s+/g, ' ').slice(0, 180) || '' });
    }
    if (method === 'use') {
      for (const argument of call.arguments.slice(1)) {
        if (ts.isIdentifier(argument) && imports.has(argument.text)) mounts.push({ receiver, route, ...imports.get(argument.text) });
      }
    }
  }
  const result = { imports, exports, routes, mounts };
  cache.set(file, result);
  return result;
}
const rows = [];
function walk(file, exported, prefix, ancestry = new Set()) {
  const data = parse(file);
  const receiver = data.exports.get(exported) || exported;
  const key = `${file}:${receiver}`;
  if (ancestry.has(key)) throw new Error(`Router cycle: ${key}`);
  const next = new Set([...ancestry, key]);
  for (const route of data.routes.filter(r => r.receiver === receiver)) {
    const url = `${prefix}/${route.route}`.replace(/\/+/g, '/').replace(/\/$/, '') || '/';
    rows.push({ method: route.method, path: url, source: path.relative(path.dirname(backend), file).replace(/\\/g, '/'), line: route.line, handler: route.handler });
  }
  for (const mount of data.mounts.filter(m => m.receiver === receiver)) {
    walk(mount.target, mount.exported, `${prefix}/${mount.route}`.replace(/\/+/g, '/'), next);
  }
}
walk(path.join(backend, 'src/routes/index.ts'), 'apiRouter', '/api');
rows.sort((a, b) => a.path.localeCompare(b.path) || a.method.localeCompare(b.method));
const keys = new Set();
for (const row of rows) {
  const key = `${row.method} ${row.path}`;
  if (keys.has(key)) throw new Error(`Duplicate route: ${key}`);
  keys.add(key);
}
const columns = ['method', 'path', 'source', 'line', 'handler'];
const csv = value => `"${String(value).replace(/"/g, '""')}"`;
fs.mkdirSync(path.dirname(output), { recursive: true });
fs.writeFileSync(output, [columns.join(','), ...rows.map(row => columns.map(c => csv(row[c])).join(','))].join('\n') + '\n');
console.log(JSON.stringify({ endpoints: rows.length, files: new Set(rows.map(r => r.source)).size, methods: rows.reduce((a, r) => ({ ...a, [r.method]: (a[r.method] || 0) + 1 }), {}), output }, null, 2));
