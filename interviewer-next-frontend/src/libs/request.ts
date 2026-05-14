import axios, { AxiosRequestConfig, AxiosResponse } from "axios";

// 创建 Axios 实例
// 区分开发和生产环境
const PROD_BASE_URL = "http://58.87.88.54";
const isDev = process.env.NODE_ENV === "development";
const myAxios = axios.create({
  // 开发环境请求 Next.js 自身，由 rewrites 代理到后端（避免跨域）
  baseURL: isDev ? "http://localhost:3008" : PROD_BASE_URL,
  timeout: 10000,
  withCredentials: true,
});

// 创建请求拦截器
myAxios.interceptors.request.use(
  async function (config) {
    // 服务端环境下，透传 cookies 给后端（避免服务端组件请求丢失登录态）
    if (typeof window === "undefined") {
      try {
        const { cookies } = await import("next/headers");
        const cookieStore = cookies();
        const allCookies = cookieStore.getAll();
        const cookieString = allCookies
          .map((c) => `${c.name}=${c.value}`)
          .join("; ");
        if (cookieString) {
          config.headers["Cookie"] = cookieString;
        }
      } catch {
        // 非 Next.js 请求上下文（如构建时），忽略
      }
    }
    return config;
  },
  function (error) {
    // 处理请求错误
    return Promise.reject(error);
  },
);

// 创建响应拦截器
myAxios.interceptors.response.use(
  // 2xx 响应触发
  function (response: AxiosResponse<any>) {
    // 处理响应数据
    const { data } = response;
    // 未登录
    if (data.code === 40100) {
      const isServer = typeof window === "undefined";
      // 服务端无法跳转，直接返回数据让调用方处理
      if (isServer) return data;
      // 不是获取用户信息接口，或者不是登录页面，则跳转到登录页面
      if (
        !response.request.responseURL.includes("user/get/login") &&
        !window.location.pathname.includes("/user/login")
      ) {
        window.location.href = `/user/login?redirect=${window.location.href}`;
      }
    } else if (data.code !== 0) {
      // 其他错误
      throw new Error(data.message ?? "服务器错误");
    }
    return data;
  },
  // 非 2xx 响应触发
  function (error) {
    // 处理响应错误
    return Promise.reject(error);
  },
);

// 修改 request 函数以返回 data 而不是完整响应
export default function request<T = any>(url: string, options?: AxiosRequestConfig): Promise<T> {
  return myAxios(url, options) as Promise<T>;
}
