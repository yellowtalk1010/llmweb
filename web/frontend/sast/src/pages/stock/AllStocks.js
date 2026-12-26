import './../../index.css';
import { useSearchParams } from "react-router-dom";
import { useState, useEffect } from "react";
import KLineChart from "./KLineChart";

/***
 * 我的购买/关注/历史模型推荐的股票展示
 */
function AllStocks() {
  const [searchParams] = useSearchParams();

  /***
   * 下来菜单中选择项
   */
  const [modules, setModules] = useState([]);
  const [selectedModule, setSelectedModule] = useState("my");
  const [selectedDateStart, setSelectedDateStart] = useState("");
  const [selectedDateEnd, setSelectedDateEnd] = useState("");

  /***
   * 拉取模型类型数据
   */
  const fetchModules = async () => {
    try {
      const response = await fetch("/stocks/moduleList");

      if (!response.ok) {
        throw new Error("获取模块列表失败");
      }

      const result = await response.json();

      if (result.code === "success") {
        setModules(result.data || []);
      }
    } catch (e) {
      console.error(e);
    }
  };

  useEffect(() => {
    fetchModules();
  }, []);

  const [allStocksData, setAllStocksData] = useState([]);
  const [keywordData, setKeywordData] = useState(""); //关键字

  // 输入框内容
  const [inputKeyword, setInputKeyword] = useState("");

  // 记录哪些行已展开：{ [rowKey]: true }
  const [expandedRows, setExpandedRows] = useState({});

  // 请求后台数据
  const fetchMoneyFlow = async (desc = "") => {
    try {
      const response = await fetch(
        `/stocks/all?desc=${encodeURIComponent(desc)}&moduleType=${selectedModule}&selectedDateEnd=${selectedDateEnd}&selectedDateStart=${selectedDateStart}`
      );

      const result = await response.json();

      console.info(result);

      if (result.code === "success") {
        setAllStocksData(Array.isArray(result.data) ? result.data : []);
        setKeywordData(result.keyword);
      }
    } catch (e) {
      console.error(e);
    }
  };

  // 页面初始化加载
  useEffect(() => {
    fetchMoneyFlow();
  }, [selectedModule]);

  // 点击检索按钮
  const handleSearch = () => {
    fetchMoneyFlow(inputKeyword);
  };

  /***
   * 删除购买
   */
  const deleteStock = async (tsCode, stockType) => {
    try {
      const response = await fetch(
        "/stocks/delete_stock?tsCode=" + tsCode + "&stockType=" + stockType,
        {
          method: "GET",
        }
      );

      if (!response.ok) {
        throw new Error("删除失败");
      }

      const result = await response.json();

      if (result.code === "success") {
        handleSearch();
      }
    } catch (e) {
      console.error(e);
      alert("请求失败");
    }
  };

  const addStock = async (tsCode, stockType) => {
    try {
      const response = await fetch(
        "/stocks/add_stock?tsCode=" + tsCode + "&stockType=" + stockType,
        {
          method: "GET",
        }
      );

      if (!response.ok) {
        throw new Error("添加失败");
      }

      const result = await response.json();

      if (result.code === "success") {
        handleSearch();
      }
    } catch (e) {
      console.error(e);
      alert("请求失败");
    }
  };

  /***
   * 展开 / 收起某一行
   */
  const toggleRow = (rowKey) => {
    setExpandedRows((prev) => {
      const next = { ...prev };

      if (next[rowKey]) {
        delete next[rowKey];
      } else {
        next[rowKey] = true;
      }

      return next;
    });
  };

  return (
    <div className="p-6">
      {/* 检索区域 */}
      <div className="mb-4 flex gap-2">
        <input
          type="date"
          value={selectedDateStart}
          onChange={(e) => setSelectedDateStart(e.target.value)}
          className="border rounded px-3 py-2"
        />
        <span className="flex items-center px-1 bg-white text-gray-500">至</span>
        <input
          type="date"
          value={selectedDateEnd}
          onChange={(e) => setSelectedDateEnd(e.target.value)}
          className="border rounded px-3 py-2"
        />
        <select
          value={selectedModule}
          onChange={(e) => {
            setSelectedModule(e.target.value);
          }}
          className="border rounded px-3 py-2"
        >
          {modules.map((item) => (
            <option key={item.cls} value={item.cls}>
              {item.name}
            </option>
          ))}
        </select>

        <input
          type="text"
          placeholder="输入股票代码或名称检索"
          value={inputKeyword}
          onChange={(e) => setInputKeyword(e.target.value)}
          className="w-full md:w-80 px-4 py-2 border rounded-lg shadow-sm focus:outline-none focus:ring-2 focus:ring-blue-400"
        />

        <button
          onClick={handleSearch}
          className="px-4 py-2 bg-blue-500 text-white rounded-lg hover:bg-blue-600"
        >
          检索
        </button>
      </div>

      <div className="text-red-500">{keywordData}</div>
      <div className="overflow-x-auto rounded-xl shadow">
        <table className="w-full text-sm border-collapse bg-white">
          <thead>
            <tr className="bg-gray-100 border-b">
              <th className="p-3 text-left border border-gray-200">序号</th>
              <th className="p-3 text-left border border-gray-200">购买</th>
              <th className="p-3 text-left border border-gray-200">关注</th>
              <th className="p-3 text-left border border-gray-200">代码/名称</th>
              <th className="p-3 text-left border border-gray-200">备注</th>
              <th className="p-3 text-left border border-gray-200">概念</th>
            </tr>
          </thead>

          <tbody>
            {allStocksData.length > 0 ? (
              allStocksData.map((item, index) => {
                const rowKey = `${item.stockCode}_${item.tradedate}`;
                const expanded = !!expandedRows[rowKey];

                return (
                  <>
                    <tr
                      key={rowKey}
                      // 购买的行设置为绿色，其他颜色设置为灰色，鼠标划过颜色加深
                      className={`border-b ${
                        item.buy
                          ? "bg-green-100 hover:bg-green-300"
                          : item.attention
                          ? "bg-yellow-100 hover:bg-yellow-300"
                          : "bg-gray-100 hover:bg-gray-300"
                      }`}
                    >
                      <td
                        className="cursor-pointer select-none"
                        onClick={() => toggleRow(rowKey)}
                        title={expanded ? "收起蜡烛图" : "展开蜡烛图"}
                      >
                        <span className="inline-block w-4 text-center mr-1">
                          {expanded ? "▼" : "▶"}
                        </span>
                        {index + 1}
                        <br />
                        {item.selectModel}
                        <br />
                        {item.tradedate}
                      </td>
                      
                      <td className="p-3">
                        {item.buy ? (
                          <span>
                            {item.buy}
                            <button
                              onClick={() =>
                                deleteStock(item.stockCode, "buy")
                              }
                              className="px-2 py-1 bg-blue-500 text-white rounded hover:bg-blue-600"
                            >
                              移除
                            </button>
                          </span>
                        ) : (
                          <span>
                            <button
                              onClick={() => addStock(item.stockCode, "buy")}
                              className="px-2 py-1 bg-blue-500 text-white rounded hover:bg-blue-600"
                            >
                              购买
                            </button>
                          </span>
                        )}
                      </td>
                      <td className="p-3">
                        {item.attention ? (
                          <span>
                            {item.attention}
                            <button
                              onClick={() =>
                                deleteStock(item.stockCode, "attention")
                              }
                              className="px-2 py-1 bg-blue-500 text-white rounded hover:bg-blue-600"
                            >
                              移除
                            </button>
                          </span>
                        ) : (
                          <span>
                            <button
                              onClick={() =>
                                addStock(item.stockCode, "attention")
                              }
                              className="px-2 py-1 bg-blue-500 text-white rounded hover:bg-blue-600"
                            >
                              关注
                            </button>
                          </span>
                        )}
                      </td>

                      <td className="p-3 max-w-[200px] break-words" style={{ minWidth: "250px" }}>
                        {item.stockCode}
                        <br />
                        <br />
                        <a
                          href={item.eastmoneyURL}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline"
                        >
                          {item.name}
                        </a>
                        <br />
                          {item.descList?.length > 0 && (
                            <>
                              <ul className="list-disc list-inside text-gray-600 text-sm space-y-1">
                                {item.descList.map((desc, index) => (
                                  <div>
                                    <span key={index} className="break-words">
                                      {desc}
                                    </span>
                                  </div>
                                ))}
                              </ul>
                            </>
                          )}
                        <br />
                        {/* 龙虎榜信息 */}
                        <a
                          href={`/pages/TopInst?ts_code=${item.stockCode}`}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline"
                        >
                          {item.topInstitutions}
                        </a>
                        <br />
                        {/* ai分析 */}
                        <a
                          href={`/pages/StockMarkdown?stockCode=${item.stockCode}`}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline"
                        >
                          {item.analysisForAI}
                        </a>
                      </td>

                      <td>
                        {item.remark}
                        <br />
                        <a
                          href={`/pages/Similarity?tsCode=${item.stockCode}&tradeDate=${item.tradedate}`}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline"
                        >
                          <span>【相似度计算】</span>
                        </a>
                      </td>

                      <td className="p-2">
                        <a
                          href={item.zjlxURL}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline cursor-pointer"
                        >
                          资金
                        </a>
                        &nbsp;&nbsp;
                        <a
                          href={item.conceptURL}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline cursor-pointer"
                        >
                          概念
                        </a>
                        &nbsp;&nbsp;
                        {item.concept}
                      </td>
                    </tr>

                    {expanded && (
                      <tr key={`${rowKey}_chart`}>
                        <td
                          colSpan={7}
                          className="p-2"
                          style={{ background: "#12121c" }}
                        >
                          <KLineChart
                            tscode={item.stockCode}
                            tradedate={item.tradedate}
                          />
                        </td>
                      </tr>
                    )}
                  </>
                );
              })
            ) : (
              <tr>
                <td colSpan="7" className="p-6 text-center text-gray-500">
                  未找到匹配数据
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export default AllStocks;