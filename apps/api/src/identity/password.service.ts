import { Injectable } from '@nestjs/common';
import { argon2id, hash, type HashOptions, verify } from 'argon2';

export type PasswordHashOptions = {
  memoryCost: number;
  timeCost: number;
  parallelism: number;
};

@Injectable()
export class PasswordService {
  private dummyHash: Promise<string> | null = null;

  constructor(private readonly options: PasswordHashOptions) {}

  hash(password: string): Promise<string> {
    return hash(password, this.argonOptions());
  }

  async verify(storedHash: string | null, password: string): Promise<boolean> {
    const target = storedHash ?? (await this.dummy());
    const matches = await verify(target, password);
    return storedHash !== null && matches;
  }

  private dummy(): Promise<string> {
    if (!this.dummyHash) {
      this.dummyHash = hash('not-a-user-password', this.argonOptions());
    }
    return this.dummyHash;
  }

  private argonOptions(): HashOptions {
    return {
      type: argon2id,
      memoryCost: this.options.memoryCost,
      timeCost: this.options.timeCost,
      parallelism: this.options.parallelism,
    };
  }
}
