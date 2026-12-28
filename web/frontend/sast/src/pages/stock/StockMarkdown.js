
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

  // 模型列表
  const [llms, setLlms] = useState([]);

  // 当前选择的模型
  const [llmType, setLlmType] = useState("");

  // 模型返回结果录入
  const [modelResult, setModelResult] = useState("");

  // 提交状态
  const [submitting, setSubmitting] = useState(false);
  const [submitMessage, setSubmitMessage] = useState("");
  const [submitError, setSubmitError] = useState("");

  // 当前 Tab：result / prompt
  const [activeTab, setActiveTab] = useState("result");

  // Prompt 复制按钮状态
  const [copyText, setCopyText] = useState("复制提示词");

  // 获取模型列表
  const fetchLlms = async () => {

    try {

      const response = await fetch("/stockAnalysisForAI/llms");

      if (!response.ok) {
        throw new Error(`模型列表请求失败: ${response.status}`);
      }

      const result = await response.json();

      if (result.code === "success") {

        const list = Array.isArray(result.data?.llms)
          ? result.data.llms
          : [];

        setLlms(list);

        if (list.length > 0) {
          setLlmType(
            typeof list[0] === "string"
              ? list[0]
              : list[0].value ?? list[0].type ?? list[0].name ?? ""
          );
        }

      } else {

        throw new Error(result.message || "模型列表获取失败");

      }

    } catch (e) {

      console.error(e);
      setSubmitError(e.message || "模型列表获取失败");

    }

  };

  // 获取股票分析内容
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

  // 提交模型返回结果
  const handleSubmitResult = async () => {

    if (!stockCode) {
      setSubmitError("缺少股票代码");
      return;
    }

    if (!llmType) {
      setSubmitError("请选择模型类型");
      return;
    }

    if (!modelResult.trim()) {
      setSubmitError("请输入模型返回结果");
      return;
    }

    try {

      setSubmitting(true);
      setSubmitMessage("");
      setSubmitError("");

      const response = await fetch("/stockAnalysisForAI/update", {

        method: "POST",

        headers: {
          "Content-Type": "application/json"
        },

        body: JSON.stringify({

          stockCode: stockCode,

          llmType: llmType,

          result: modelResult

        })

      });

      if (!response.ok) {
        throw new Error(`提交失败: ${response.status}`);
      }

      const result = await response.json();

      if (result.code === "success") {

        setSubmitMessage("模型结果提交成功！");

        // 清空输入框
        setModelResult("");

      } else {

        throw new Error(result.message || "模型结果提交失败");

      }

    } catch (e) {

      console.error(e);
      setSubmitError(e.message || "提交异常");

    } finally {

      setSubmitting(false);

    }

  };

  useEffect(() => {

    fetchMarkdown();
    fetchLlms();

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

                {/* 模型结果录入区域 */}
                <div className="mb-6 p-5 bg-slate-50 border border-slate-200 rounded-lg">

                  <h3 className="text-lg font-bold text-slate-800 mb-4">
                    模型分析结果录入
                  </h3>

                  {/* 模型类型选择 */}
                  <div className="mb-4">

                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      选择模型类型
                    </label>

                    <select
                      value={llmType}
                      onChange={(e) => setLlmType(e.target.value)}
                      className="
                        w-full
                        border border-gray-300
                        rounded-lg
                        px-3 py-2
                        bg-white
                        text-sm
                        focus:outline-none
                        focus:ring-2
                        focus:ring-blue-500
                      "
                    >

                      <option value="">
                        请选择模型
                      </option>

                      {llms.map((item, index) => {

                        const value =
                          typeof item === "string"
                            ? item
                            : item.value ?? item.type ?? item.name;

                        const label =
                          typeof item === "string"
                            ? item
                            : item.label ?? item.name ?? item.value ?? item.type;

                        return (
                          <option key={index} value={value}>
                            {label}
                          </option>
                        );

                      })}

                    </select>

                  </div>

                  {/* 模型返回结果 */}
                  <div className="mb-4">

                    <label className="block text-sm font-medium text-gray-700 mb-2">
                      模型返回结果
                    </label>

                    <textarea
                      value={modelResult}
                      onChange={(e) => setModelResult(e.target.value)}
                      rows={10}
                      placeholder="请将 ChatGPT、DeepSeek、Claude 等模型返回的分析结果粘贴到这里..."
                      className="
                        w-full
                        border border-gray-300
                        rounded-lg
                        p-4
                        text-sm
                        leading-7
                        resize-y
                        focus:outline-none
                        focus:ring-2
                        focus:ring-blue-500
                      "
                    />

                  </div>

                  {/* 提交按钮及字数 */}
                  <div className="flex items-center justify-between flex-wrap gap-3">

                    <span className="text-xs text-gray-500">
                      当前输入 {modelResult.length} 个字符
                    </span>

                    <button
                      onClick={handleSubmitResult}
                      disabled={submitting || !modelResult.trim() || !llmType}
                      className="
                        px-6 py-2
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
                      {submitting ? "正在提交..." : "提交模型结果"}
                    </button>

                  </div>

                  {/* 提交成功提示 */}
                  {submitMessage && (

                    <div className="mt-4 text-green-600 text-sm">
                      ✓ {submitMessage}
                    </div>

                  )}

                  {/* 提交失败提示 */}
                  {submitError && (

                    <div className="mt-4 text-red-500 text-sm">
                      {submitError}
                    </div>

                  )}

                </div>

                {/* Prompt 原文 */}
                <div>

                  <h3 className="text-lg font-bold text-slate-800 mb-3">
                    Prompt 提示词
                  </h3>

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

              </div>

            )}

          </div>

        </div>

      )}

    </div>

  );

}

export default StockMarkdown;
