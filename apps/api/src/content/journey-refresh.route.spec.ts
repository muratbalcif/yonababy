import 'reflect-metadata';
import { RequestMethod } from '@nestjs/common';
import { METHOD_METADATA, PATH_METADATA } from '@nestjs/common/constants';
import { ContentController } from './content.controller.js';

describe('GET /api/v1/content/journey/refresh', () => {
  it('is registered on the content controller before the id route', () => {
    expect(Reflect.getMetadata(PATH_METADATA, ContentController)).toBe('content');
    const proto = ContentController.prototype as unknown as Record<string, unknown>;
    expect(Reflect.getMetadata(PATH_METADATA, proto.refreshJourney)).toBe('journey/refresh');
    expect(Reflect.getMetadata(METHOD_METADATA, proto.refreshJourney)).toBe(RequestMethod.GET);
    expect(Reflect.getMetadata(PATH_METADATA, proto.read)).toBe(':id');
    const names = Object.getOwnPropertyNames(proto);
    expect(names.indexOf('refreshJourney')).toBeLessThan(names.indexOf('read'));
  });
});
