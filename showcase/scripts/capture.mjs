// Plays one scene: a .gif output is recorded, any other is the still the scene takes.
// Usage: node capture.mjs <app url> <scene file> <repository dir>, in the runner (run.sh capture)
import { existsSync, mkdirSync } from 'node:fs';
import { basename, dirname, join } from 'node:path';
import { pathToFileURL } from 'node:url';
import { openStudio } from './studio.mjs';

const [base, sceneFile, repoDir] = process.argv.slice(2);
const { scene } = await import(pathToFileURL(sceneFile).href);
const output = join(repoDir, scene.output);
mkdirSync(dirname(output), { recursive: true });

const studio = await openStudio(base, output, scene.settings);
try {
  await studio.signIn();
  await scene.play(studio);
  if (output.endsWith('.gif')) {
    studio.saveGif();
  } else if (!existsSync(output)) {
    throw new Error(`${basename(sceneFile)} took no still image (studio.still())`);
  }
} finally {
  await studio.close();
}
console.log('Saved', output);
