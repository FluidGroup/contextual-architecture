import { mobile } from '@e2e-dev/mobile';
import type { E2EConfig } from 'e2e';

const app = { bundleId: 'dev.example.contextstarter' };

export default {
  tests: ['tests/**/*.e2e.ts'],
  targets: [
    { name: 'ios', engine: mobile({ platform: 'ios', device: process.env.E2E_IOS_DEVICE }), app },
    { name: 'android', engine: mobile({ platform: 'android', device: process.env.E2E_ANDROID_DEVICE }), app },
  ],
  workers: 1,
} satisfies E2EConfig;
