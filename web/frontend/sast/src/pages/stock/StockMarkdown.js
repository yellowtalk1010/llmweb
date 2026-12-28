import { useSearchParams } from "react-router-dom";
import { useState, useEffect } from "react";

import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";

function StockMarkdown() {

  const [searchParams] = useSearchParams();

  const stockCode = searchParams.get("stockCode");

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [llmResult, setLlmResult] = useState("");
  const [prompt, setPrompt] = useState("");

  // 当前 Tab：result / prompt
  const [activeTab, setActiveTab] = useState("result");

  // Prompt 复制按钮状态
  const [copyText, setCopyText] = useState("复制提示词");

  const fetchMarkdown = async () => {

    if (!stockCode) {
      setError("缺少股票代码参数 stockCode");
      setLoading(false);
      return;
    }

    try {

      setLoading(true);
      setError("");

      setLlmResult("");
      setPrompt("");

      const response = await fetch(
        "/stockAnalysisForAI/getContent?stockCode=" +
        encodeURIComponent(stockCode)
      );

      if (!response.ok) {
        throw new Error(`请求失败: ${response.status}`);
      }

      const result = await response.json();

      console.log("接口返回:", result);

      if (result.code === "success") {

        const data = result.data || {};

        const resultContent =
          typeof data.llmResult === "string"
            ? data.llmResult
            : "";

        const promptContent =
          typeof data.prompt === "string"
            ? data.prompt
            : "";

        setLlmResult(resultContent);
        setPrompt(promptContent);

        // 根据 llmResult 是否为空决定默认 Tab
        setActiveTab(
          resultContent.trim()
            ? "result"
            : "prompt"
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

  // 复制 Prompt
  const handleCopyPrompt = async () => {

    if (!prompt) return;

    try {

      await navigator.clipboard.writeText(prompt);

      setCopyText("复制成功 ✓");

      setTimeout(() => {
        setCopyText("复制提示词");
      }, 2000);

    } catch (e) {

      console.error("复制失败:", e);

      setCopyText("复制失败");

      setTimeout(() => {
        setCopyText("复制提示词");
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

      {/* 主体内容 */}
      {!loading && !error && (

        <div className="max-w-6xl mx-auto">

          <div className="bg-white rounded-xl shadow p-6">

            {/* Tab 导航 */}
            <div className="flex items-center justify-between border-b mb-6">

              <div className="flex gap-6">

                <button
                  onClick={() => setActiveTab("result")}
                  className={`
                    pb-3 px-2 text-sm font-medium border-b-2 transition-colors
                    ${
                      activeTab === "result"
                        ? "border-blue-600 text-blue-600"
                        : "border-transparent text-gray-500 hover:text-gray-800"
                    }
                  `}
                >
                  分析结果
                </button>

                <button
                  onClick={() => setActiveTab("prompt")}
                  className={`
                    pb-3 px-2 text-sm font-medium border-b-2 transition-colors
                    ${
                      activeTab === "prompt"
                        ? "border-blue-600 text-blue-600"
                        : "border-transparent text-gray-500 hover:text-gray-800"
                    }
                  `}
                >
                  Prompt 提示词
                </button>

              </div>

              {/* 只有 Prompt Tab 显示复制按钮 */}
              {activeTab === "prompt" && (

                <button
                  onClick={handleCopyPrompt}
                  disabled={!prompt}
                  className="
                    mb-2 px-4 py-2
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

              )}

            </div>

            {/* 分析结果 Tab */}
            {activeTab === "result" && (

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

                {llmResult.trim() ? (

                  <ReactMarkdown remarkPlugins={[remarkGfm]}>
                    {llmResult}
                  </ReactMarkdown>

                ) : (

                  <div className="text-gray-400 text-center py-16">
                    暂无分析结果，请查看 Prompt 提示词。
                  </div>

                )}

              </article>

            )}

            {/* Prompt Tab */}
            {activeTab === "prompt" && (

              <div>

                {prompt ? (

                  <pre
                    className="
                      whitespace-pre-wrap
                      break-words
                      bg-slate-50
                      border
                      border-slate-200
                      rounded-lg
                      p-5
                      text-sm
                      text-slate-700
                      leading-7
                      overflow-x-auto
                    "
                  >
                    {prompt}
                  </pre>

                ) : (

                  <div className="text-gray-400 text-center py-16">
                    暂无 Prompt 提示词
                  </div>

                )}

              </div>

            )}

          </div>

        </div>

      )}

    </div>

  );

}

export default StockMarkdown;