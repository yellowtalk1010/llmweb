package zuk.tu_share.module

import org.apache.commons.lang3.StringUtils
import zuk.similar.{SimilartyDto, SimilartyUtil}
import zuk.tu_share.dto.ModuleHistoryDailyData

/***
 * 历史最低成交量
 */
class MA9_Model extends IModel {

  var stockDto: StockDto = _
  var reason = ""
  var similartyDto: SimilartyDto = null

  override def buyReason(): String = this.reason

  override def getStockDto(): StockDto = {
    stockDto
  }

  override def backTestStep: Int = 10

  override def run(days: List[ModuleHistoryDailyData]): Unit = {

    val ma9_2 = new MA9_2_Model
    ma9_2.run(days)
    if(ma9_2.stockDto != null
      && StringUtils.isNotBlank(ma9_2.stockDto.tsStock.ts_code)){

      val head = days.head
      this.similartyDto = SimilartyUtil.getTsCode(head.ts_code, head.trade_date)
      if (this.similartyDto != null
        && this.similartyDto.sampleNumber > 10 //样本数量10个
        && this.similartyDto.winate >= 0.6) {
        //添加形态验证
        stockDto = ma9_2.stockDto
        stockDto.warningUpperShadow = super.upperShadow(days)
      }

    }

//    val LEN = 30 //历史30个交易日
//    if(days.size > LEN){
//      val head = days.head
//      val preList = days.slice(1, LEN-1)
//      val pre = preList.head
//      val minVolDay = preList.minBy(_.vol.toDouble) //最低成交量
//      if(minVolDay.vol.toDouble >= pre.vol.toDouble
//        && pre.change.toFloat < 5
//        && pre.change.toFloat > -5
//
//        && preList.filter(_.change.toFloat > 9.8).size >= 1 //历史出现过涨停情况
//
//        && preList.filter(e=>e.low.toDouble > head.low.toDouble).size > preList.size / 2  //目前价格在历史上处于最低
//
//        && !head.name.toUpperCase.contains("ST")
//        && head.change.toFloat > 3
////        && head.change.toFloat < 6
//
//        && head.vol.toDouble > pre.vol.toDouble
////        && head.vol.toDouble < pre.vol.toDouble * 2
//      ){
//        //当前成交量是历史最低成交量
//        val tsStock = super.findTsStock(head.ts_code)
//        if(tsStock!=null){
//
//          this.similartyDto = SimilartyUtil.getTsCode(head.ts_code, head.trade_date)
//          if (this.similartyDto != null
//            && this.similartyDto.sampleNumber > 10 //样本数量10个
//            && this.similartyDto.winate >= 0.6) {
//            //添加形态验证
//            stockDto = new StockDto(days.head.trade_date, tsStock, super.limitUp(days), super.limitDown(days), super.changeUpRate(days))
//            stockDto.warningUpperShadow = super.upperShadow(days)
//          }
//        }
//      }
//    }

  }


  override def desc(): String = {
    "过去两个月最低缩量（回测10天）"
  }

  override def reference: Float = {
    0.0
  }

  override def warnUpperShadow: String = this.stockDto.warningUpperShadow

  override def getSimilartyDto(): SimilartyDto = this.similartyDto
}
