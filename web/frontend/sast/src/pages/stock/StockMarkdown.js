
import { useSearchParams } from "react-router-dom";
import { useState, useEffect } from "react";

import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import rehypeRaw from "rehype-raw";
import rehypeSanitize from "rehype-sanitize";
import { ColorType } from "lightweight-charts";

function StockMarkdown() {
  const [searchParams] = useSearchParams();

  const stockCode = searchParams.get("stockCode");

  // 页面状态
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // 分析内容
  const [llmResultId, setLlmResultId] = useState("");
  const [llmResult, setLlmResult] = useState("");
  const [prompt, setPrompt] = useState("");

  // 模型列表及模型代码
  const [llms, setLlms] = useState([]);
  const [llmType, setLlmType] = useState("");

  // 模型运行结果输入
  const [modelResult, setModelResult] = useState("");

  // 提交状态
  const [submitting, setSubmitting] = useState(false);
  const [submitMessage, setSubmitMessage] = useState("");
  const [submitError, setSubmitError] = useState(false);

  // Tab
  const [activeTab, setActiveTab] = useState("result");

  // 复制按钮
  const [copyText, setCopyText] = useState("复制 Prompt");

  /**
   * 获取模型代码
   *
   * 优先使用 code 字段。
   * 兼容 value、type、name 字段。
   */
  const getLlmValue = (item) => {
    if (typeof item === "string") {
      return item;
    }

    return item.code ?? item.value ?? item.type ?? item.name ?? "";
  };

  /**
   * 获取模型显示名称
   */
  const getLlmLabel = (item) => {
    if (typeof item === "string") {
      return item;
    }

    return (
      item.label ??
      item.name ??
      item.description ??
      item.code ??
      item.value ??
      item.type ??
      ""
    );
  };

  /**
   * 1. 获取模型列表
   *
   * 页面初始化时调用一次。
   * 获取成功后默认选择第一个模型。
   */
  useEffect(() => {
    let cancelled = false;

    const fetchLlms = async () => {
      try {
        const response = await fetch("/stockAnalysisForAI/llms");

        if (!response.ok) {
          throw new Error(`获取模型列表失败：${response.status}`);
        }

        const result = await response.json();

        if (result.code !== "success") {
          throw new Error(result.message || "获取模型列表失败");
        }

        const list = result.data?.llms || [];

        if (cancelled) return;

        setLlms(list);

        if (list.length > 0) {
          // 默认选择第一个模型
          setLlmType(getLlmValue(list[0]));
        } else {
          setLoading(false);
          setError("后台没有返回可用模型");
        }
      } catch (err) {
        if (!cancelled) {
          console.error("获取模型列表失败：", err);
          setError(err.message || "获取模型列表失败");
          setLoading(false);
        }
      }
    };

    fetchLlms();

    return () => {
      cancelled = true;
    };
  }, []);

  /**
   * 2. 获取股票分析内容
   *
   * 每次 stockCode 或 llmType 变化时自动查询。
   *
   * GET:
   * /stockAnalysisForAI/getContent
   *   ?stockCode=股票代码
   *   &llmType=模型代码
   */
  useEffect(() => {
    if (!stockCode || !llmType) {
      return;
    }

    let cancelled = false;

    const fetchMarkdown = async () => {
      setLoading(true);
      setError("");

      // 清除上一个模型的内容，避免显示旧数据
      setLlmResult("");
      setLlmResultId("");
      setPrompt("");
      setModelResult("");
      setSubmitMessage("");

      try {
        const params = new URLSearchParams({
          stockCode: stockCode,
          llmType: llmType
        });

        const response = await fetch(
          `/stockAnalysisForAI/getContent?${params.toString()}`
        );

        if (!response.ok) {
          throw new Error(`请求失败：${response.status}`);
        }

        const result = await response.json();

        if (result.code !== "success") {
          throw new Error(result.message || "获取分析内容失败");
        }

        if (cancelled) return;

        const data = result.data || {};

        setLlmResult(data.llmResult || "");
        setLlmResultId(data.llmResultId || "");
        setPrompt(data.prompt || "");

      } catch (err) {
        if (!cancelled) {
          console.error("获取股票分析内容失败：", err);
          setError(err.message || "获取股票分析内容失败");
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    fetchMarkdown();

    return () => {
      cancelled = true;
    };
  }, [stockCode, llmType]);

  /**
   * 3. 选择模型
   *
   * 修改模型代码后，useEffect 会自动触发查询。
   */
  const handleLlmChange = (e) => {
    const code = e.target.value;

    setLlmType(code);
    setSubmitMessage("");
    setSubmitError(false);
  };

  /**
   * 4. 复制 Prompt
   */
  const handleCopyPrompt = async () => {
    if (!prompt) {
      return;
    }

    try {
      await navigator.clipboard.writeText(prompt);

      setCopyText("复制成功");

      setTimeout(() => {
        setCopyText("复制 Prompt");
      }, 2000);

    } catch (err) {
      console.error("复制失败：", err);

      setCopyText("复制失败");

      setTimeout(() => {
        setCopyText("复制 Prompt");
      }, 2000);
    }
  };

  /**
   * 5. 提交模型运行结果
   *
   * POST /stockAnalysisForAI/update
   *
   * JSON:
   * {
   *   stockCode,
   *   llmType,
   *   result
   * }
   */
  const handleSubmitResult = async () => {
    if (!stockCode) {
      setSubmitError(true);
      setSubmitMessage("缺少股票代码");
      return;
    }

    if (!llmType) {
      setSubmitError(true);
      setSubmitMessage("请先选择模型");
      return;
    }

    if (!modelResult.trim()) {
      setSubmitError(true);
      setSubmitMessage("请输入模型运行结果");
      return;
    }

    setSubmitting(true);
    setSubmitMessage("");
    setSubmitError(false);

    try {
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
        throw new Error(`请求失败：${response.status}`);
      }

      const result = await response.json();

      if (result.code === "success") {
        setSubmitError(false);
        setSubmitMessage("模型运行结果提交成功");

        setModelResult("");

        // 提交成功后，重新查询当前模型的数据
        const params = new URLSearchParams({
          stockCode: stockCode,
          llmType: llmType
        });

        const refreshResponse = await fetch(
          `/stockAnalysisForAI/getContent?${params.toString()}`
        );

        if (refreshResponse.ok) {
          const refreshResult = await refreshResponse.json();

          if (refreshResult.code === "success") {
            setLlmResult(refreshResult.data?.llmResult || "");
            setPrompt(refreshResult.data?.prompt || "");
          }
        }
      } else {
        throw new Error(result.message || "提交失败");
      }

    } catch (err) {
      console.error("提交模型结果失败：", err);

      setSubmitError(true);
      setSubmitMessage(err.message || "提交失败");

    } finally {
      setSubmitting(false);
    }
  };

  // 加载状态
  if (loading) {
    return (
      <div className="flex items-center justify-center py-20">
        <div className="text-gray-500 text-lg">
          正在加载股票分析内容...
        </div>
      </div>
    );
  }

  // 错误状态
  if (error) {
    return (
      <div className="p-6">
        <div className="bg-red-50 border border-red-200 text-red-600 rounded-lg p-4">
          {error}
        </div>
      </div>
    );
  }

  return (
    <div className="w-full p-4">

      {/* 股票代码 */}
      <div className="mb-4 text-sm text-gray-500">
        股票代码：
        <span className="font-semibold text-gray-800">
          {stockCode}
        </span>
      </div>

      {/* ================= 模型选择公共区域 ================= */}
      <div className="mb-4">
        <label className="block text-sm font-medium text-gray-700 mb-2">
          选择模型
        </label>

        <select
          value={llmType}
          onChange={handleLlmChange}
          className="
            w-full
            md:w-1/2
            px-3
            py-2
            border
            border-gray-300
            rounded-lg
            bg-white
            focus:outline-none
            focus:ring-2
            focus:ring-blue-500
          "
        >
          <option value="">请选择模型</option>

          {llms.map((item, index) => {
            const value = getLlmValue(item);
            const label = getLlmLabel(item);

            return (
              <option key={index} value={value}>
                {label}
              </option>
            );
          })}
        </select>

        <div className="mt-2 text-xs text-gray-500">
          当前模型代码：{llmType || "未选择"}
        </div>
      </div>

      {/* ================= Tab 导航栏 ================= */}
      <div className="flex border-b border-gray-200 mb-4">

        <button
          onClick={() => setActiveTab("result")}
          className={`px-4 py-3 text-sm font-medium transition-colors ${
            activeTab === "result"
              ? "border-b-2 border-blue-600 text-blue-600"
              : "text-gray-500 hover:text-gray-700"
          }`}
        >
          分析结果
        </button>

        <button
          onClick={() => setActiveTab("prompt")}
          className={`px-4 py-3 text-sm font-medium transition-colors ${
            activeTab === "prompt"
              ? "border-b-2 border-blue-600 text-blue-600"
              : "text-gray-500 hover:text-gray-700"
          }`}
        >
          Prompt 提示词
        </button>

      </div>

      {/* ================= 分析结果 Tab ================= */}
      
       
      
      {activeTab === "result" && (
        
        <div className="w-full">
          
           <div className="w-full">
            <span style={{ color: "red" }}>
              {llmResultId}
            </span>
          </div>

          {llmResult ? (
            <div
              className="
                prose
                prose-sm
                md:prose-base
                max-w-none
                prose-table:border-collapse
                prose-th:border
                prose-th:border-gray-300
                prose-th:bg-gray-100
                prose-th:px-3
                prose-th:py-2
                prose-td:border
                prose-td:border-gray-300
                prose-td:px-3
                prose-td:py-2
                prose-pre:bg-gray-900
                prose-pre:text-white
                overflow-x-auto
              "
            >
              <ReactMarkdown
                remarkPlugins={[remarkGfm]}
                rehypePlugins={[rehypeRaw, rehypeSanitize]}
              >
                {llmResult}
              </ReactMarkdown>
            </div>
          ) : (
            <div className="text-gray-400 text-center py-16">
              当前模型暂无分析结果
            </div>
          )}

        </div>
      )}

      {/* ================= Prompt 提示词 Tab ================= */}
      {activeTab === "prompt" && (
        <div className="w-full space-y-5">

          {/* 模型运行结果输入区域 */}
          <div className="border border-gray-200 rounded-lg p-4 bg-gray-50">

            <label className="block text-sm font-semibold text-gray-700 mb-3">
              模型运行结果
            </label>

            <textarea
              value={modelResult}
              onChange={(e) => setModelResult(e.target.value)}
              placeholder="请将大模型运行 Prompt 后得到的完整结果粘贴到这里..."
              rows={8}
              className="
                w-full
                p-3
                border
                border-gray-300
                rounded-lg
                bg-white
                text-sm
                leading-6
                resize-y
                focus:outline-none
                focus:ring-2
                focus:ring-blue-500
              "
            />

            <div className="flex flex-wrap items-center justify-between gap-3 mt-3">

              <div className="text-xs text-gray-500">
                当前股票：{stockCode}
                <span className="ml-3">
                  当前模型代码：{llmType || "未选择"}
                </span>
              </div>

              <button
                onClick={handleSubmitResult}
                disabled={submitting || !llmType}
                className="
                  px-5
                  py-2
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
                {submitting ? "正在提交..." : "提交模型运行结果"}
              </button>

            </div>

            {/* 提交状态 */}
            {submitMessage && (
              <div
                className={`mt-3 text-sm ${
                  submitError ? "text-red-600" : "text-green-600"
                }`}
              >
                {submitMessage}
              </div>
            )}

          </div>

          {/* Prompt 原文 */}
          <div>

            {/* 复制按钮：右上角 */}
            <div className="flex justify-end mb-3">
              <button
                onClick={handleCopyPrompt}
                disabled={!prompt}
                className="
                  px-4
                  py-2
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

            {/* Prompt 内容 */}
            {prompt ? (
              <pre
                className="
                  w-full
                  whitespace-pre-wrap
                  break-words
                  bg-gray-50
                  border
                  border-gray-200
                  rounded-lg
                  p-4
                  text-sm
                  leading-6
                  text-gray-800
                  overflow-x-auto
                "
              >
                {prompt}
              </pre>
            ) : (
              <div className="text-gray-400 text-center py-16">
                当前模型暂无 Prompt 提示词
              </div>
            )}

          </div>

        </div>
      )}

    </div>
  );
}

export default StockMarkdown;
