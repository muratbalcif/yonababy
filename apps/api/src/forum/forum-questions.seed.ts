import 'dotenv/config';
import { forumQuestionMode } from './forum-questions.js';

const decision = forumQuestionMode(process.env);
if (decision.mode === 'refused') {
  throw new Error(decision.reason);
}
if (decision.mode === 'dry-run') {
  console.log('Dry-run: hazır sorular yazılmadı. Yazmak için FORUM_QUESTIONS_CONFIRM=yes gerekir.');
  process.exit(0);
}

const loaded = await import('./forum-questions.write.js') as { writeForumQuestions: () => Promise<void> };
await loaded.writeForumQuestions();
