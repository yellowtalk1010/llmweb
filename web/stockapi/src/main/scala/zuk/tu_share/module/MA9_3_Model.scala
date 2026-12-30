package zuk.tu_share.module

import zuk.similar.{SimilartyDto, SimilartyUtil}
import zuk.tu_share.dto.ModuleHistoryDailyData
import zuk.tu_share.utils.Dataset_model_back_result_dir

/***
 * 在model9_2中选择放量或暴涨，ma5》ma10》ma20的
 */



class MA9_3_Model extends IModel {

  var stockDto: StockDto = _
  var reason = ""
  var similartyDto: SimilartyDto = null

  override def buyReason(): String = this.reason

  override def getStockDto(): StockDto = {
    stockDto
  }

  override def backTestStep: Int = 10

  override def run(days: List[ModuleHistoryDailyData]): Unit = {
    val MA9_2_RES_LIST = Dataset_model_back_result_dir.getModelBackResultMap.get(classOf[MA9_2_Model].getSimpleName.toUpperCase)
    val head = days.head
    val list = MA9_2_RES_LIST.filter(_.stockCode.equals(head.ts_code))
    if(list.size>0) {
      if (head.ma.ma5.compareTo(head.ma.ma10) > 0
        && head.ma.ma10.compareTo(head.ma.ma20) > 0
        && head.ma.ma20.compareTo(head.ma.ma30) > 0
      ) {
        val tsStock = super.findTsStock(head.ts_code)
        if (tsStock != null) {
          stockDto = new StockDto(days.head.trade_date, tsStock, super.limitUp(days), super.limitDown(days), super.changeUpRate(days))
          stockDto.warningUpperShadow = super.upperShadow(days)
        }
      }
    }

  }


  override def desc(): String = {
    "在model9_2中选择放量或暴涨，ma5>ma10>ma20"
  }

  override def reference: Float = {
    0.0
  }

  override def warnUpperShadow: String = this.stockDto.warningUpperShadow

  override def getSimilartyDto(): SimilartyDto = this.similartyDto
}
