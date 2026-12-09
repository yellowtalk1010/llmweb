package zuk.tu_share.module

import org.apache.commons.lang3.StringUtils
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.dto.{ModuleHistoryDailyData, TopInst}
import zuk.tu_share.utils.{Dataset_all_stocks_csv_file, Dataset_module_history_rtk_dir, Dataset_top_Inst_dir}

import java.io.File
import java.nio.file.{Path, Paths}
import java.util
import scala.collection.mutable.ListBuffer
import java.math.{BigDecimal, RoundingMode}
import scala.jdk.CollectionConverters.*



object MA8_Model {


  val topInstMap = new util.HashMap[String, List[TopInst]]()

  load()

  def createKey(topInst: TopInst): String = topInst.trade_date + "." + topInst.ts_code

  def load(): Unit = synchronized {
    if(topInstMap==null || topInstMap.isEmpty){
  
      val mapList = Dataset_top_Inst_dir.getData().asScala.toList.flatMap(_._2.asScala)
        .groupBy(e=>createKey(e)) //根据 （日期 + 股票代码） 分组
        .map(tp2=>(tp2._1, tp2._2.filter(e=>StringUtils.isNotBlank(e.sell) && StringUtils.isNotBlank(e.buy) && StringUtils.isNotBlank(e.net_buy))))
        .filter(_._2.size>0)
        .toList
        .sortBy(_._1)
        .reverse
        .map(ls=>{
          //将当天股票的游资明细聚合计算
          val head = ls._2.head
          val topInst = new TopInst
          topInst.ts_code = head.ts_code
          topInst.ts_name = head.ts_name
          topInst.trade_date = head.trade_date
          topInst.sell = ls._2.map(_.sell.toFloat).sum.toString
          topInst.buy = ls._2.map(_.buy.toFloat).sum.toString
          topInst.net_buy = ls._2.map(_.net_buy.toFloat).sum.toString
          topInst
        })
        .groupBy(_.ts_code)

      mapList.foreach(tp2 => {
        topInstMap.put(tp2._1, tp2._2)
      })

      println(s"股票总数:${topInstMap.size}")

    }
  }
}

class MA8_Model extends IModel {

  var stockDto: StockDto = _

  override def getStockDto(): StockDto = {
    stockDto
  }

  override def backTestStep: Int = 5

  override def run(days: List[ModuleHistoryDailyData]): Unit = {
//    println(MA8_Model.topInstMap.size)
    val head = days.head
    val second = days(1)
    val topInstList = MA8_Model.topInstMap.get(second.ts_code)
    if(topInstList!=null 
      && topInstList.size>0
    ){
      val preList = topInstList.filter(_.trade_date.equals(second.trade_date))
      if(preList.size == 0 ){
        return 
      }
      println(s"${second.ts_code}, ${second.name}, ${second.trade_date}")
      
      val topInstHead = preList.head
      if(topInstHead.net_buy.toFloat<0){
        //如果上一个交易日，龙虎榜卖出为负
        val min = List(Math.abs(topInstHead.buy.toFloat), Math.abs(topInstHead.sell.toFloat)).min
        val divideValue = new BigDecimal(Math.abs(topInstHead.net_buy.toFloat)).divide(new BigDecimal(min), 4, RoundingMode.UP).floatValue()
        if(head.high.toFloat > second.close.toFloat
//          && head.change.toFloat > 0
//          && second.change.toFloat > 0
          && head.vol.toFloat < second.vol.toFloat * 0.75 //缩量越多越好
          && divideValue > 0.3
        ){
          val tsStock = Dataset_all_stocks_csv_file.getTsStock(days.head.ts_code)
          stockDto = new StockDto(days.head.trade_date, tsStock, super.limitUp(days), super.limitDown(days), super.changeUpRate(days))
          stockDto.warningUpperShadow = super.upperShadow(days)
        }
      }
    }


  }


  override def desc(): String = {
    "龙虎榜净卖出为负，缩量上涨（关键在缩量越大越好）"
  }

  override def reference: Float = {
    0.0
  }

  override def warnUpperShadow: String = this.stockDto.warningUpperShadow

}
