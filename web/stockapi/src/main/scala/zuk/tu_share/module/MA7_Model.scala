package zuk.tu_share.module

import com.alibaba.fastjson2.JSONObject
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import zuk.similar.{SimilartyDto, SimilartyUtil}
import zuk.tu_share.backtest.BackTestDto
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.dto.ModuleHistoryDailyData
import zuk.tu_share.utils.{Dataset_all_stocks_csv_file, Dataset_module_history_rtk_dir, ListOrderCheck}

import java.io.File
import java.math.{BigDecimal, RoundingMode}
import java.nio.charset.Charset
import java.util
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

object MA7_Model {

  val modelBlackTestResultList = ListBuffer[BackTestDto]()
  val modelBlackTestResultMap = new util.HashMap[String, List[BackTestDto]]()

  load()

  def load(): Unit = synchronized {
    if(modelBlackTestResultList==null || modelBlackTestResultList.isEmpty){
      val modelBlckTestResultPath = ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir + File.separator + classOf[MA7_1_Model].getSimpleName.toUpperCase
      val modelBlckTestResultFile = new File(modelBlckTestResultPath)
      val lines = FileUtils.readLines(modelBlckTestResultFile, Charset.forName("UTF-8"))
      lines.asScala.foreach(line=>{
        try {
          val jsonObj = JSONObject.parseObject(line)
          if (jsonObj != null
            && jsonObj.get("stockType") != null
            && jsonObj.get("stockType").toString.toUpperCase.equals(classOf[MA7_1_Model].getSimpleName.toUpperCase) //从MA7_1中选择
          ) {
            val backTestDto = new BackTestDto
            backTestDto.stockType = jsonObj.get("stockType").toString
            backTestDto.stockCode = jsonObj.get("stockCode").toString
            backTestDto.stockName = jsonObj.get("stockName").toString
            backTestDto.tradedate = jsonObj.get("tradedate").toString
            modelBlackTestResultList += backTestDto
          }
        }
        catch {
          case exception: Exception =>
            exception.printStackTrace()
        }

      })
      modelBlackTestResultList.groupBy(_.stockCode).foreach(tp2=>{
        val stockCode = tp2._1
        val ls = tp2._2.sortBy(e=>(e.tradedate)).reverse.toList
        val list = if(ls.size>5){
          ls.take(5)
        } else {
          ls
        }
        modelBlackTestResultMap.put(stockCode, list)
      })
    }

  }
}

/***
 * 底部放巨量
 */
class MA7_Model extends IModel {

  var num = 60
  var stockDto: StockDto = _
  var similartyDto: SimilartyDto = null

  override def getStockDto(): StockDto = stockDto

  override def run(days1: List[ModuleHistoryDailyData]): Unit = {

    val head = days1.head

    val ma7BlackTestMap = MA7_Model.modelBlackTestResultMap
    val list = ma7BlackTestMap.get(head.ts_code) //从历史回测数据中获取数据

    val days = if(list!= null && list.size > 0){
      val ls = days1.filter(e=>{
        !list.map(_.tradedate).contains(e.trade_date)
      })
      //移除回测数据中的交易日
      ls
    }
    else{
      days1
    }

    if (days.size < num){
      return
    }

    val historyDays = days.slice(1, days.length)
    //过去历史最高价
    val historyHigh = historyDays.map(_.high.toFloat).max
    //过去历史最低价
    val historyLow = historyDays.map(_.low.toFloat).min
    //平均交易量
    val avgVol = new BigDecimal(historyDays.map(_.vol.toFloat).sum).divide(new BigDecimal(historyDays.size), 2, RoundingMode.UP).floatValue()

    //最近20天
    val recentDays = days.slice(1, 20)
    val recentAvgVol = new BigDecimal(recentDays.map(_.vol.toFloat).sum).divide(new BigDecimal(recentDays.size), 2, RoundingMode.UP).floatValue()

    //相比最高价，跌去的比例
    val downRate = new BigDecimal(historyHigh - head.low.toFloat).divide(new BigDecimal(historyHigh),2,RoundingMode.UP)
    //相比最高加，涨幅的比例
    val upRate = new BigDecimal(head.high.toFloat - historyLow).divide(new BigDecimal(historyLow),2,RoundingMode.UP)
    //交易量的比例
    val recentVolRate = new BigDecimal(head.vol).divide(new BigDecimal(recentAvgVol), 2, RoundingMode.UP).floatValue() //

    if(downRate.floatValue() > 0.4 //相比历史最高价，跌超4个点
      && upRate.floatValue() < 0.5 //相比历史最低价，涨幅小于5个点，（这样还有比较大的获益空间，获利盘比较小，抛压也比较小）
      && recentVolRate > 2.0 //相比历史平均交易量，放量2倍
      && (ListOrderCheck.isDecreasing(recentDays.reverse.map(_.ma.ma30.floatValue()))
      || ListOrderCheck.isDecreasing(recentDays.reverse.map(_.ma.ma20.floatValue())))
      && head.ma.ma30.floatValue() > head.ma.ma20.floatValue()
      //      && head.ma.ma20.floatValue() > List(head.ma.ma10.floatValue(), head.ma.ma5.floatValue()).max
      && head.change.toFloat > 2.0
    ){

      val tsStock = Dataset_all_stocks_csv_file.getTsStock(days.head.ts_code)
      val head = days.head
      val upperPrice = tsStock.calcUpperLimit(head.ts_code, head.pre_close.toFloat) //涨停价

      this.similartyDto = SimilartyUtil.getTsCode(head.ts_code, head.trade_date)

      if(similartyDto != null 
        && similartyDto.sampleNumber > 0 
        && similartyDto.winate > 0.6
        && head.close.toFloat < upperPrice.floatValue()  //未涨停
      ){
        //添加形态分析
        stockDto = new StockDto(days.head.trade_date, tsStock, super.limitUp(days), super.limitDown(days), super.changeUpRate(days))
        stockDto.warningUpperShadow = super.upperShadow(days)
        
        if (StringUtils.isNotBlank(head.total_mv)) {
          stockDto.totalMV = new BigDecimal(head.total_mv).divide(new BigDecimal(10000), 2, RoundingMode.UP).floatValue()
          stockDto.preChangeRate = new BigDecimal(head.change).setScale(2, RoundingMode.HALF_UP).floatValue()
        }
        else {
          stockDto.totalMV = new BigDecimal(days(1).total_mv).divide(new BigDecimal(10000), 2, RoundingMode.UP).floatValue()
          stockDto.preChangeRate = new BigDecimal(days(1).change).setScale(2, RoundingMode.HALF_UP).floatValue()
        }
      }


    }

  }

  override def desc(): String = "底部放巨量"

  override def reference: Float = 0.0

  override def warnUpperShadow: String = this.stockDto.warningUpperShadow

  override def backTestStep: Int = 10

  override def getSimilartyDto(): SimilartyDto = this.similartyDto
}
