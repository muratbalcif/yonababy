import { HealthController } from './health.controller.js';

describe('HealthController', () => {
  it('reports the API without claiming the database is healthy', () => {
    const controller = new HealthController();

    expect(controller.getHealth()).toEqual({
      status: 'ok',
      service: 'yonababy-api',
      database: 'not_checked',
    });
  });
});
