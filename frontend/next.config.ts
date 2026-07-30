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
    ],
  },
};

export default nextConfig;
