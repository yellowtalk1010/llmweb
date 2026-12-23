
import { useState, useEffect } from "react";

function RiskStocks() {
  const [loading, setLoading] = useState(true);
  const [riskList, setRiskList] = useState([]);

  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState({
    stockCode: "",
    stockName: "",
    dangersDesc: ""
  });

  // 获取风险股票列表
  const fetchRiskList = async () => {
    try {
      setLoading(true);

      const response = await fetch("/dangers/list");

      if (!response.ok) {
        throw new Error(`请求失败: ${response.status}`);
      }

      const result = await response.json();

      if (result.code === "success") {
        setRiskList(result.data ?? []);
      } else {
        console.error("获取风险股票失败:", result);
      }
    } catch (err) {
      console.error("获取风险股票异常:", err);
    } finally {
      setLoading(false);
    }
  };

  // 打开新增弹窗
  const handleOpenAdd = () => {
    setEditing(null);

    setForm({
      stockCode: "",
      stockName: "",
      dangersDesc: ""
    });

    setShowModal(true);
  };

  // 打开修改弹窗
  const handleOpenEdit = (item) => {
    setEditing(item);

    setForm({
      stockCode: item.stockCode ?? "",
      stockName: item.stockName ?? "",
      dangersDesc: item.dangersDesc ?? ""
    });

    setShowModal(true);
  };

  // 关闭弹窗
  const handleClose = () => {
    if (submitting) return;

    setShowModal(false);
    setEditing(null);
  };

  // 表单提交
  const handleSubmit = async () => {
    if (!form.stockCode.trim()) {
      alert("请输入股票代码");
      return;
    }

    try {
      setSubmitting(true);

      const isEdit = editing !== null;

      const url = "/dangers/update"

      const method = "POST";

      const response = await fetch(url, {
        method,
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify(form)
      });

      if (!response.ok) {
        throw new Error(`请求失败: ${response.status}`);
      }

      const result = await response.json();

      if (result.code === "success") {
        setShowModal(false);
        setEditing(null);

        setForm({
          stockCode: "",
          stockName: "",
          dangersDesc: ""
        });

        await fetchRiskList();
      } else {
        alert(result.msg || (isEdit ? "修改失败" : "添加失败"));
      }
    } catch (err) {
      console.error("提交风险股票异常:", err);
      alert("提交失败，请稍后重试");
    } finally {
      setSubmitting(false);
    }
  };

  // 修改表单
  const handleFormChange = (field, value) => {
    setForm(prev => ({
      ...prev,
      [field]: value
    }));
  };

  useEffect(() => {
    fetchRiskList();
  }, []);

  return (
    <div className="p-6 bg-slate-100 min-h-screen">

      {/* 页面标题 */}
      <div className="bg-white rounded-xl shadow p-6 mb-6">

        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">

          <div>
            <h1 className="text-2xl font-bold mb-2">
              风险股票管理
            </h1>

            <div className="text-gray-600">
              管理需要重点关注的风险股票代码
            </div>
          </div>

          <button
            onClick={handleOpenAdd}
            className="bg-blue-600 hover:bg-blue-700 text-white px-5 py-2.5 rounded-lg font-medium shadow-sm transition"
          >
            + 添加风险股票
          </button>

        </div>

      </div>


      {/* 风险股票列表 */}
      <div className="bg-white rounded-xl shadow">

        <div className="p-5 border-b flex items-center justify-between">

          <div>
            <h2 className="text-xl font-bold">
              风险股票列表
            </h2>

            <div className="text-sm text-gray-500 mt-1">
              共 {riskList.length} 条记录
            </div>
          </div>

          <button
            onClick={fetchRiskList}
            disabled={loading}
            className="text-blue-600 hover:text-blue-800 disabled:text-gray-400 font-medium"
          >
            {loading ? "刷新中..." : "刷新数据"}
          </button>

        </div>

        {loading ? (

          <div className="text-center py-16 text-gray-500">
            <div className="text-lg">
              数据加载中...
            </div>
          </div>

        ) : (

          <div className="overflow-x-auto">

            <table className="w-full text-sm">

              <thead>

                <tr className="bg-gray-100 text-gray-700">

                  <th className="p-4 text-left whitespace-nowrap">
                    序号
                  </th>

                  <th className="p-4 text-left whitespace-nowrap">
                    股票名称
                  </th>

                  <th className="p-4 text-left min-w-64">
                    风险描述
                  </th>

                  <th className="p-4 text-left whitespace-nowrap">
                    创建时间
                  </th>

                  <th className="p-4 text-center whitespace-nowrap">
                    操作
                  </th>

                </tr>

              </thead>

              <tbody>

                {riskList.length === 0 ? (

                  <tr>
                    <td
                      colSpan={6}
                      className="p-12 text-center text-gray-400"
                    >
                      暂无风险股票数据
                    </td>
                  </tr>

                ) : (

                  riskList.map((item, index) => (

                    <tr
                      key={item.stockCode ?? index}
                      className="border-b hover:bg-slate-50 transition"
                    >

                      <td className="p-4 text-gray-500">
                        {index + 1}
                      </td>

                      <td className="p-4 font-medium text-gray-800">
                        
                        {item.stockCode}
                        <br/>
                        <br/>
                        <a
                          href={item.eastmoneyURL}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-blue-600 underline"
                        >
                          {item.stockName || "-"}
                        </a>

                      </td>

                      <td className="p-4 text-gray-600 whitespace-pre-wrap">
                        {item.dangersDesc || "-"}
                      </td>

                      <td className="p-4 text-gray-500 whitespace-nowrap">
                        {item.createtime || "-"}
                      </td>

                      <td className="p-4 text-center">

                        <button
                          onClick={() => handleOpenEdit(item)}
                          className="bg-blue-50 hover:bg-blue-100 text-blue-700 px-4 py-1.5 rounded-lg font-medium transition"
                        >
                          修改
                        </button>

                      </td>

                    </tr>

                  ))

                )}

              </tbody>

            </table>

          </div>

        )}

      </div>

      {/* 新增 / 修改弹窗 */}
      {showModal && (

        <div
          className="fixed inset-0 z-50 bg-black/40 flex items-center justify-center p-4"
          onMouseDown={(e) => {
            if (e.target === e.currentTarget) {
              handleClose();
            }
          }}
        >

          <div className="bg-white rounded-2xl shadow-2xl w-full max-w-lg overflow-hidden">

            {/* 弹窗标题 */}
            <div className="px-6 py-5 border-b flex items-center justify-between">

              <div>
                <h3 className="text-xl font-bold text-gray-800">
                  {editing ? "修改风险股票" : "添加风险股票"}
                </h3>

                <p className="text-sm text-gray-500 mt-1">
                  {editing
                    ? "修改当前股票的风险信息"
                    : "添加需要重点关注的股票"}
                </p>
              </div>

              <button
                onClick={handleClose}
                disabled={submitting}
                className="text-gray-400 hover:text-gray-700 text-2xl disabled:opacity-40"
              >
                ×
              </button>

            </div>

            {/* 表单内容 */}
            <div className="p-6 space-y-5">

              {/* 股票代码 */}
              <div>

                <label className="block text-sm font-medium text-gray-700 mb-2">
                  股票代码
                  <span className="text-red-500 ml-1">*</span>
                </label>

                <input
                  value={form.stockCode}
                  onChange={(e) =>
                    handleFormChange("stockCode", e.target.value)
                  }
                  placeholder="请输入股票代码，如 300427"
                  disabled={!!editing || submitting}
                  className="w-full border border-gray-300 rounded-lg px-4 py-3 outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 disabled:bg-gray-100 disabled:text-gray-500 transition"
                />

              </div>

              {/* 股票名称 */}
              <div>

                <label className="block text-sm font-medium text-gray-700 mb-2">
                  股票名称
                </label>

                <input
                  value={form.stockName}
                  onChange={(e) =>
                    handleFormChange("stockName", e.target.value)
                  }
                  placeholder="请输入股票名称，如 红相股份"
                  disabled={submitting}
                  className="w-full border border-gray-300 rounded-lg px-4 py-3 outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition"
                />

              </div>

              {/* 风险描述 */}
              <div>

                <label className="block text-sm font-medium text-gray-700 mb-2">
                  风险描述
                </label>

                <textarea
                  value={form.dangersDesc}
                  onChange={(e) =>
                    handleFormChange("dangersDesc", e.target.value)
                  }
                  placeholder="请输入风险描述..."
                  rows={5}
                  disabled={submitting}
                  className="w-full border border-gray-300 rounded-lg px-4 py-3 outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 resize-y transition"
                />

              </div>

            </div>

            {/* 弹窗底部按钮 */}
            <div className="px-6 py-4 bg-gray-50 border-t flex justify-end gap-3">

              <button
                onClick={handleClose}
                disabled={submitting}
                className="px-5 py-2.5 rounded-lg border border-gray-300 text-gray-700 hover:bg-gray-100 disabled:opacity-50 transition"
              >
                取消
              </button>

              <button
                onClick={handleSubmit}
                disabled={submitting}
                className="px-6 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white font-medium disabled:bg-blue-300 transition"
              >
                {submitting
                  ? "提交中..."
                  : editing
                    ? "保存修改"
                    : "确认添加"}
              </button>

            </div>

          </div>

        </div>

      )}

    </div>
  );
}

export default RiskStocks;
