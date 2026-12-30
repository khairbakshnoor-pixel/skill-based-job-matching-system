import { cp, mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const projectRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const webSource = resolve(projectRoot, 'src', 'main', 'resources', 'web');
const outputDirectory = resolve(projectRoot, 'dist');

await mkdir(outputDirectory, { recursive: true });
await cp(webSource, outputDirectory, { recursive: true });

const indexPath = resolve(outputDirectory, 'index.html');
const html = await readFile(indexPath, 'utf8');
const appScript = '<script src="/app.js" defer></script>';
if (!html.includes(appScript)) {
  throw new Error('The deployment build could not find the frontend script tag.');
}
await writeFile(indexPath, html.replace(
  appScript,
  '<script>window.SKILLBRIDGE_STATIC_DEMO = true;</script>\n  ' + appScript
), 'utf8');
console.log('Built the Vercel static demo in dist/.');
