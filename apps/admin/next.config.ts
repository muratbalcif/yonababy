import type { NextConfig } from 'next';

const nextConfig: NextConfig = {
  transpilePackages: ['@yonababy/shared'],
  // Next, geliştirme kaynaklarını localhost dışında keser. Yönetim paneli 127.0.0.1
  // üzerinden açılınca HMR kapanır ve giriş formu hidrasyon almadan GET olur.
  allowedDevOrigins: ['127.0.0.1'],
};

export default nextConfig;
