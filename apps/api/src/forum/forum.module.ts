import { Module } from '@nestjs/common';
import { IdentityModule } from '../identity/identity.module.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { ForumAdminController } from './forum-admin.controller.js';
import { ForumWriteLimit } from './forum-write-limit.js';
import { ForumModerationService } from './forum-moderation.service.js';
import { FORUM_DB } from './forum.db.js';
import { ForumController } from './forum.controller.js';
import { ForumService } from './forum.service.js';
import { PrismaForumDb } from './prisma-forum.db.js';

@Module({
  imports: [IdentityModule],
  controllers: [ForumController, ForumAdminController],
  providers: [
    ForumWriteLimit,
    {
      provide: FORUM_DB,
      inject: [PrismaService],
      useFactory: (prisma: PrismaService) => new PrismaForumDb(prisma),
    },
    ForumService,
    ForumModerationService,
  ],
})
export class ForumModule {}
