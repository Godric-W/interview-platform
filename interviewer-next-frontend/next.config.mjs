// /** @type {import('next').NextConfig} */
// const nextConfig = {
//     typescript: {
//         // !! WARN !!
//         // Dangerously allow production builds to successfully complete even if
//         // your project has type errors.
//         // !! WARN !!
//         ignoreBuildErrors: true,
//     },
// };
//
// export default nextConfig;
/** @type {import('next').NextConfig} */
const nextConfig = {
    output: "standalone",
    async rewrites() {
        return [
            {
                source: "/api/:path*",
                destination: "http://localhost:8101/api/:path*",
            },
        ];
    },
};

export default nextConfig;
