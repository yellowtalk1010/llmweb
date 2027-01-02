package zuk.tu_share.module

import zuk.similar.{SimilartyDto, SimilartyUtil}
import zuk.tu_share.dto.ModuleHistoryDailyData
import zuk.tu_share.utils.Dataset_model_back_result_dir

import java.math.{BigDecimal, RoundingMode}
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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

    //当前日期回退40天40
    //    val date = LocalDate.now().minusDays(60)
    //    val dateStr = date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))

    val dayList = if(days.length > 60){
      days.take(60)
    }
    else {
      days
    }
    val lastDay = dayList.last


    //获取 M9_2 模型回测近60天的结果集
    val ma9_2_res_list  = Dataset_model_back_result_dir.getModelBackResultMap.get(classOf[MA9_2_Model].getSimpleName.toUpperCase)
    ma9_2_res_list.filter(_.stockCode.equals(lastDay.ts_code)).foreach(resDto=>{
      // 结果集
      if(dayList.last.trade_date.toLong <= resDto.tradedate.toLong && resDto.tradedate.toLong <= dayList.head.trade_date.toLong){

        val hitList = dayList
          .filter(_.trade_date.toLong >= resDto.tradedate.toLong)
          .filter(day => {
            day.ma != null
              && day.ma.ma5.compareTo(day.ma.ma10) > 0
              && day.ma.ma10.compareTo(day.ma.ma20) > 0
//              && day.ma.ma20.compareTo(day.ma.ma25) > 0
              && day.ma.ma20.compareTo(day.ma.ma30) > 0
//              && day.ma.ma30.compareTo(day.ma.ma60) > 0
          })

        if (hitList.size == 2) {
          val highChangeList = hitList.map(e=>{
            (new BigDecimal(e.high.toFloat - e.pre_close.toFloat).divide(new BigDecimal(e.pre_close), 5, RoundingMode.DOWN)).multiply(new BigDecimal(100)).floatValue()
          })
          //连续两天ma5》ma10》ma20》ma30
          val isContinue = this.isContinue(hitList, days)
          if (isContinue
            && hitList.head.trade_date.equals(dayList.head.trade_date)
//            && hitList.filter(e=>e.open.toFloat < e.close.toFloat).size == hitList.size
          ) {

            //这两日的平均成交量，是过去5天平均成交量的多少倍，越大越好
            val volRate = new BigDecimal(hitList.map(_.vol.toFloat).sum / hitList.size)
              .divide(new BigDecimal(dayList.slice(hitList.size, hitList.size + 5).map(_.vol.toFloat).sum / dayList.slice(hitList.size, hitList.size + 5).size), 4, RoundingMode.DOWN).floatValue()

            //todo 仅出现一次
            val tsStock = super.findTsStock(dayList.head.ts_code)
            if (tsStock != null
//              && volRate > 1
            ) {
              //todo 并且刚好是今天
              stockDto = new StockDto(days.head.trade_date, tsStock, super.limitUp(days), super.limitDown(days), super.changeUpRate(days))
              stockDto.warningUpperShadow = super.upperShadow(days)

              stockDto.pushReason = s"近2日平均成交量是过去5天平均成交量的${volRate}倍，越大越好"
            }
          }
        }

      }
    })

  }

  //判断是否连续
  private def isContinue(hitList: List[ModuleHistoryDailyData], days: List[ModuleHistoryDailyData]): Boolean = {

    val minTradedate = hitList.minBy(_.trade_date.toLong).trade_date
    val maxTradedate = hitList.maxBy(_.trade_date.toLong).trade_date

    val filterDays = days.filter(e=>e.trade_date.toLong >= minTradedate.toLong && e.trade_date.toLong <= maxTradedate.toLong)

    filterDays.size == hitList.size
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
