"use client";
import React, { useEffect, useState } from "react";
import "./index.css";

/**
 * 全局底部栏组件
 * @constructor
 */
export default function GlobalFooter() {
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  // 确保服务端和客户端渲染一致
  const currentYear = mounted ? new Date().getFullYear() : new Date().getFullYear();

  return (
    <div className="global-footer">
      <div>© {currentYear} 面试刷题平台</div>
    </div>
  );
}
