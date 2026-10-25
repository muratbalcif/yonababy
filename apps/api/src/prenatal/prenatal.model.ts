export type PrenatalDefinition = {
  id: string;
  code: string;
  titleTr: string;
  titleEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  startDay: number | null;
  endDay: number | null;
  category: string;
  testKind: string;
  recommendationType: string;
  screeningGroup: string | null;
  sourceName: string;
  sourceUrl: string;
  guidelineVersion: string;
  isActive: boolean;
  sortOrder: number;
};

export type PrenatalAttachment = {
  id: string;
  userTestId: string;
  storageKey: string;
  originalFileName: string;
  mimeType: string;
  size: number;
  createdAt: string;
};

export type PrenatalUserRow = {
  id: string;
  userId: string;
  pregnancyId: string | null;
  definitionId: string | null;
  customTitle: string | null;
  status: string;
  appointmentAt: string | null;
  completedAt: string | null;
  doctorName: string | null;
  hospitalName: string | null;
  notes: string | null;
  reminderEnabled: boolean;
  reminderAt: string | null;
  reminderSentAt: string | null;
  createdAt: string;
  updatedAt: string;
  attachments: PrenatalAttachment[];
};

export type PrenatalPregnancy = {
  id: string;
  startDate: string;
  status: string;
};
