import 'reflect-metadata';
import { RequestMethod } from '@nestjs/common';
import { METHOD_METADATA, PATH_METADATA } from '@nestjs/common/constants';
import { ContentController } from './content.controller.js';

describe('GET /api/v1/content/journey/refresh', () => {
  it('is registered on the content controller before the id route', () => {
    expect(Reflect.getMetadata(PATH_METADATA, ContentController)).toBe('content');
    const proto = ContentController.prototype as unknown as Record<string, unknown>;
    const refreshJourney = handler(proto, 'refreshJourney');
    const read = handler(proto, 'read');
    expect(Reflect.getMetadata(PATH_METADATA, refreshJourney)).toBe('journey/refresh');
    expect(Reflect.getMetadata(METHOD_METADATA, refreshJourney)).toBe(RequestMethod.GET);
    expect(Reflect.getMetadata(PATH_METADATA, read)).toBe(':id');
    const names = Object.getOwnPropertyNames(proto);
    expect(names.indexOf('refreshJourney')).toBeLessThan(names.indexOf('read'));
  });
});

function handler(proto: Record<string, unknown>, name: string): object {
  const value = proto[name];
  if (typeof value !== 'function') {
    throw new Error(`${name} bulunamadı.`);
  }
  return value;
}
