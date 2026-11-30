import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  images: {
    // Backend runs on localhost in dev, which Next.js treats as a private IP
    // and blocks by default (SSRF protection). Safe here since it's local-only.
    dangerouslyAllowLocalIP: true,
    remotePatterns: [
      {
        protocol: "http",
        hostname: "localhost",
        port: "8080",
        pathname: "/uploads/**",
      },
      {
        protocol: "https",
        hostname: "placehold.co",
      },
      {
        protocol: "https",
        hostname: "loremflickr.com",
      },
      {
        protocol: "https",
        hostname: "cdnv2.tgdd.vn",
      },
      {
        protocol: "https",
        hostname: "cdn.tgdd.vn",
      },
      {
        protocol: "https",
        hostname: "www.bachhoaxanh.com",
      },
      {
        protocol: "https",
        hostname: "sunhouse.com.vn",
      },
    ],
  },
};

export default nextConfig;
