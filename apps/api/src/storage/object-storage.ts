export const OBJECT_STORAGE = Symbol('OBJECT_STORAGE');

export type StoredObject = {
  storageKey: string;
  body: Uint8Array;
  mimeType: string;
};

export interface ObjectStorage {
  put(object: StoredObject): Promise<void>;
  delete(storageKey: string): Promise<void>;
  createSignedUrl(storageKey: string, expiresInSeconds: number): Promise<string>;
  read(storageKey: string): Promise<Uint8Array | null>;
}

export class StorageNotConfigured extends Error {
  constructor() {
    super('storage_not_configured');
  }
}

export class UnconfiguredObjectStorage implements ObjectStorage {
  async put(): Promise<void> {
    throw new StorageNotConfigured();
  }

  async delete(): Promise<void> {
    throw new StorageNotConfigured();
  }

  async createSignedUrl(): Promise<string> {
    throw new StorageNotConfigured();
  }

  async read(): Promise<Uint8Array | null> {
    return null;
  }
}

export class MemoryObjectStorage implements ObjectStorage {
  readonly objects = new Map<string, StoredObject>();

  async put(object: StoredObject): Promise<void> {
    this.objects.set(object.storageKey, object);
  }

  async delete(storageKey: string): Promise<void> {
    this.objects.delete(storageKey);
  }

  async createSignedUrl(storageKey: string, expiresInSeconds: number): Promise<string> {
    if (!this.objects.has(storageKey)) {
      throw new StorageNotConfigured();
    }
    return `memory://${encodeURIComponent(storageKey)}?expires=${expiresInSeconds}`;
  }

  async read(storageKey: string): Promise<Uint8Array | null> {
    return this.objects.get(storageKey)?.body ?? null;
  }
}
