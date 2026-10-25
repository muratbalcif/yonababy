import 'dotenv/config';
import { describeForumStarter, forumStarterMode } from './forum-starter.js';

const decision = forumStarterMode(process.env);
if (decision.mode === 'refused') {
  throw new Error(decision.reason);
}

console.log(describeForumStarter());

if (decision.mode === 'dry-run') {
  console.log('Dry-run: veritabanına yazılmadı. Yazmak için FORUM_STARTER_CONFIRM=yes gerekir.');
  process.exit(0);
}

const writeModule = './forum-starter.write.js';
const loaded = await import(writeModule) as { writeForumStarter: () => Promise<void> };
await loaded.writeForumStarter();
