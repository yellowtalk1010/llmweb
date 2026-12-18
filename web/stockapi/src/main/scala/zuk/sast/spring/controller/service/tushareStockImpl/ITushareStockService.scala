package zuk.sast.spring.controller.service.tushareStockImpl

import org.apache.commons.lang3.StringUtils
import zuk.sast.spring.controller.TushareStockControllerDTO
import zuk.sast.spring.controller.component.TushareInitMA4ModelMA5ModelComponent
import zuk.sast.spring.controller.service.tushareStockImpl.QuerTushareStockDto
import zuk.tu_share.utils.Dataset_module_history_rtk_dir

case class QuerTushareStockDto(desc: String,
                               status: String,
                               selectedDateStart: String,
                               selectedDateEnd: String
                              )

trait ITushareStockService {

  def getType(): String
  
  def getStocks(dto: QuerTushareStockDto = null): java.util.List[TushareStockControllerDTO]

  /** *
   * 获取购买股票
   *
   * @return
   */
  def getAllBuy(): Set[String] = {
    TushareInitMA4ModelMA5ModelComponent.getStockEntityList.filter(_.stockType.equals(TushareInitMA4ModelMA5ModelComponent.buy_str)).map(_.stockCode).toSet
  }

  /** *
   * 获取关注股票
   *
   * @return
   */
  def getAllAttention(): Set[String] = {
    TushareInitMA4ModelMA5ModelComponent.getStockEntityList.filter(_.stockType.equals(TushareInitMA4ModelMA5ModelComponent.attention_str)).map(_.stockCode).toSet
  }

  /** *
   * 计算股票在交易日期中股票换手率的活跃度
   *
   * @param stockCode 股票代码
   * @param tradeDate 交易日期
   * @return
   */
  def calStockActive(stockCode: String, tradeDate: String = null): String = {
    val calActiveList = if(StringUtils.isNotBlank(tradeDate)){
      Dataset_module_history_rtk_dir.getDataForSelect(stockCode).filter(_.trade_date.toLong <= tradeDate.toLong)
    }
    else {
      Dataset_module_history_rtk_dir.getDataForSelect(stockCode)
    }
    val calActiveLs = if (calActiveList.size > 30) {
      calActiveList.take(30)
    }
    else {
      calActiveList
    }
    if (calActiveLs.size == 0) {
      return ""
    }
    import java.math.*
    val size = calActiveLs.filter(_.turnover_rate.toFloat >= 3.0).size
    val rate = new BigDecimal(size).divide(new BigDecimal(calActiveLs.size), 2, RoundingMode.UP).floatValue()
    s"【活跃度：${rate}】"
  }


}
