import { Injectable, type PipeTransform } from '@nestjs/common';
import { ApiError } from '../common/api-error.js';

@Injectable()
export class RejectUnexpectedBodyPipe implements PipeTransform {
  transform(value: unknown): unknown {
    if (!value || typeof value !== 'object') {
      return value;
    }
    if (Object.keys(value).length > 0) {
      throw new ApiError(
        400,
        'validation_error',
        'İstek gövdesi kabul edilmiyor.',
      );
    }
    return value;
  }
}
