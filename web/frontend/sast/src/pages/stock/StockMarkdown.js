import { useSearchParams } from "react-router-dom";
import { useState, useEffect } from "react";

import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import rehypeRaw from "rehype-raw";
import rehypeSanitize from "rehype-sanitize";

function StockMarkdown() {

  const [searchParams] = useSearchParams();

  const stockCode = searchParams.get("stockCode");

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [markdown, setMarkdown] = useState("");

  // 复制按钮状态
  const [copyText, setCopyText] = useState("复制全文");

  const fetchMarkdown = async () => {

    if (!stockCode) {
      setError("缺少股票代码参数 stockCode");
      setLoading(false);
      return;
    }

    try {

      setLoading(true);
      setError("");
      setMarkdown("");

      const response = await fetch(
        "/stockAnalysisForAI/getContent?stockCode=" +
        encodeURIComponent(stockCode)
      );

      if (!response.ok) {
        throw new Error(`请求失败: ${response.status}`);
      }

      const result = await response.json();

      if (result.code === "success") {

        setMarkdown(
          typeof result.data.resultLines === "string"
            ? result.data.resultLines
            : ""
        );

      } else {

        throw new Error(
          result.message || "Markdown 数据获取失败"
        );

      }

    } catch (e) {

      console.error(e);
      setError(e.message || "请求异常");

    } finally {

      setLoading(false);

    }
  };

  // 复制 Markdown 全文
  const handleCopy = async () => {

    if (!markdown) {
      return;
    }

    try {

      await navigator.clipboard.writeText(markdown);

      setCopyText("复制成功 ✓");

      setTimeout(() => {
        setCopyText("复制全文");
      }, 2000);

    } catch (e) {

      console.error("复制失败:", e);
      setCopyText("复制失败");

      setTimeout(() => {
        setCopyText("复制全文");
      }, 2000);

    }
  };

  useEffect(() => {

    fetchMarkdown();

  }, [stockCode]);

  return (

    <div className="p-6 bg-slate-100 min-h-screen">

      {/* 加载状态 */}
      {loading && (
        <div className="text-center text-lg py-20">
          数据加载中...
        </div>
      )}

      {/* 错误提示 */}
      {!loading && error && (

        <div className="bg-white rounded-xl shadow p-8 text-center">

          <div className="text-red-500 text-lg font-bold">
            数据加载失败
          </div>

          <div className="text-gray-500 mt-3">
            {error}
          </div>

          <button
            onClick={fetchMarkdown}
            className="mt-5 px-5 py-2 bg-blue-600 text-white rounded-lg"
          >
            重新加载
          </button>

        </div>

      )}

      {/* Markdown 内容 */}
      {!loading && !error && (

        <div className="max-w-6xl mx-auto">

          <div className="bg-white rounded-xl shadow p-8">

            {/* 顶部工具栏 */}
            <div className="flex justify-end items-center mb-5">

              <button
                onClick={handleCopy}
                disabled={!markdown}
                className="
                  px-4 py-2
                  bg-blue-600
                  hover:bg-blue-700
                  disabled:bg-gray-400
                  text-white
                  text-sm
                  font-medium
                  rounded-lg
                  shadow
                  transition-colors
                "
              >
                {copyText}
              </button>

            </div>

            {/* Markdown 展示区域 */}
            <article
              className="
                prose prose-slate max-w-none
                prose-headings:font-bold
                prose-h1:text-3xl
                prose-h2:text-2xl
                prose-h3:text-xl
                prose-table:border-collapse
                prose-th:bg-slate-100
                prose-th:p-3
                prose-td:p-3
                prose-td:border
                prose-th:border
                prose-pre:bg-slate-900
                prose-pre:text-white
                prose-blockquote:border-blue-500
              "
            >

              <ReactMarkdown
                remarkPlugins={[remarkGfm]}
                rehypePlugins={[
                  rehypeRaw,
                  rehypeSanitize
                ]}
              >
                {markdown}
              </ReactMarkdown>

            </article>

          </div>

        </div>

      )}

    </div>

  );

}

export default StockMarkdown;