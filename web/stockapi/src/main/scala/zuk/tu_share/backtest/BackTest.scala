package zuk.tu_share.backtest

import com.alibaba.fastjson2.JSONObject
import com.alibaba.fastjson2.JSONWriter.Feature
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.dto.ModuleHistoryDailyData
import zuk.tu_share.module.*
import zuk.tu_share.pass.PassFactory
import zuk.tu_share.send.ToBackTest
import zuk.tu_share.utils.{Dataset_all_stocks_csv_file, Dataset_module_history_rtk_dir}
import zuk.utils.SendMail

import java.io.{File, FileOutputStream}
import java.math.{BigDecimal, RoundingMode}
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.{math, util}
import java.util.Date
import java.util.concurrent.atomic.AtomicInteger
import scala.beans.BeanProperty
import scala.collection.mutable
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

case class BackTestDto() {
  @BeanProperty var stockCode: String = null
  @BeanProperty var stockName: String = null
  @BeanProperty var stockType: String = null
  @BeanProperty var tradedate: String = null

}

object BackTest {

  //增量回测模型名称集
  var incrementBacktestModNameSet = Array(
    classOf[MA7_Model],
    classOf[MA11_Model],
//    classOf[MA9_1_Model],
//    classOf[MA9_2_Model],
    classOf[MA9_Model]
  ).map(_.getSimpleName.toUpperCase).toSet

  //全量回测模型名称集
  var fullBacktestModNameSet = Array(
    classOf[MA4_Model],
    classOf[MA5_Model],
    classOf[MA7_1_Model],
    classOf[MA8_Model], //这个只做回测，不做引擎分析
    classOf[MA10_Model], //这个只做回测，不做引擎分析
    classOf[MA9_1_Model],
    classOf[MA9_2_Model],
//    classOf[MA11_Model],
//    classOf[MA7_Model],
//    classOf[MA9_Model]
  ).map(_.getSimpleName.toUpperCase).toSet

  /***
   * 全量回测
   * 
   * @param map
   */
  def fullBacktest(map: mutable.HashMap[String, List[ModuleHistoryDailyData]]): Unit = {

    if(fullBacktestModNameSet.size == 0){
      return
    }
    
    val funllBacktestFinishModules = ListBuffer[IModel]()
    val fullCount = new AtomicInteger(0)
    map.toList.foreach(tp2 => {
      val stockCode = tp2._1 //股票代码
      val stockName = tp2._2.head.name //股票名称

      //全量回测
      for (i <- 0 to ParseCammandParam.param.back_step) {
        val stockDataList = tp2._2.slice(i, tp2._2.size) //股票数据集
        println(s"全量回测${stockCode}, ${stockName}, ${stockDataList.last.trade_date} 至 ${stockDataList.head.trade_date}, 共 ${stockDataList.size} 条, 进度= ${fullCount.incrementAndGet()}/${map.size * (ParseCammandParam.param.back_step + 1)}")

        val fullBacktestModules = PassFactory.engineModuleList().filter(m => fullBacktestModNameSet.map(_.toUpperCase).contains(m.getClass.getSimpleName.toUpperCase))
        if(fullBacktestModules.size > 0){
          PassFactory.doModule_1(fullBacktestModules, stockDataList)
          funllBacktestFinishModules ++= fullBacktestModules.filter(e => e.getStockDto() != null && e.getStockDto().tsStock != null)  
        }
      }
    })
    //保存全量回测分析的结果集
    BackTest.saveFullBacktestModuleResult(funllBacktestFinishModules.toList)
    
    this.analysis_winRate(fullBacktestModNameSet, map)


    this.mockWinRate(fullBacktestModNameSet)
    
  }

  /***
   * 增量回测
   * 
   * @param map
   */
  def incrementBacktest(map: mutable.HashMap[String, List[ModuleHistoryDailyData]]): Unit = {


    if(incrementBacktestModNameSet.size == 0){
      return
    }

    val incrementBacktestFinishModules = ListBuffer[IModel]()
    val incrementCount = new AtomicInteger(0)
    map.toList.foreach(tp2 => {
      val stockCode = tp2._1 //股票代码
      val stockName = tp2._2.head.name //股票名称

      val LEN = 20 //增量分析最近20个交易日
      for (i <- 0 to LEN) {
        val stockDataList = tp2._2.slice(i, tp2._2.size) //股票数据集
        println(s"增量回测${stockCode}, ${stockName}, ${stockDataList.last.trade_date} 至 ${stockDataList.head.trade_date}, 共 ${stockDataList.size} 条, 进度= ${incrementCount.incrementAndGet()}/${map.size * (LEN + 1)}")
 
        val incrementBacktestModules = PassFactory.engineModuleList().filter(m => incrementBacktestModNameSet.map(_.toUpperCase).contains(m.getClass.getSimpleName.toUpperCase))
        if(incrementBacktestModules.size > 0){
          PassFactory.doModule_1(incrementBacktestModules, stockDataList)
          incrementBacktestFinishModules ++= incrementBacktestModules.filter(e => e.getStockDto() != null && e.getStockDto().tsStock != null)  
        }
      }
    })
    //保存增量回测分析的结果集
    BackTest.saveIncrementBacktestModuleResult(incrementBacktestFinishModules.toList)

    this.analysis_winRate(incrementBacktestModNameSet, map)

    this.mockWinRate(incrementBacktestModNameSet)
  }

  /**
   * 分析胜率
   *
   * @param map
   */
  private def analysis_winRate(backtestModNameSet: Set[String], map: mutable.HashMap[String, List[ModuleHistoryDailyData]]): Unit = {

    new File(ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir).listFiles().filter(f=>backtestModNameSet.contains(f.getName)).foreach(f=>{
      
      val clsName = f.getName
      
      val iModel = PassFactory.engineModuleList().filter(_.getClass.getSimpleName.toUpperCase.equals(clsName.toUpperCase)).head
      
      val jsonObjList = FileUtils.readLines(f, "UTF-8").asScala.map(l=> {
        val jsonObj = JSONObject.parseObject(l)
        jsonObj
      })

      jsonObjList.foreach(jsonObj=> {

        val stockType = jsonObj.get("stockType").asInstanceOf[String]
        val stockCode = jsonObj.get("stockCode").asInstanceOf[String]
        val stockName = jsonObj.get("stockName").asInstanceOf[String]
        val tradedate = jsonObj.get("tradedate").asInstanceOf[String]

        if(!map.get(stockCode).isEmpty //股票需要在历史数据中存在
          && map.get(stockCode).get.filter(_.trade_date.equals(tradedate)).size > 0 //需要存在买点
        ){

          val dailyList = map.get(stockCode).get
          //todo 寻找买点
          val buy = dailyList.filter(_.trade_date.equals(tradedate)).head

          val buy_tsStock = Dataset_all_stocks_csv_file.getTsStock(buy.ts_code)
          val buyFutureList = dailyList.filter(_.trade_date.toLong > buy.trade_date.toLong).sortBy(_.trade_date.toLong) //倒序，从小到大
          //todo 寻找回测的卖点列表
          var sellTradeDate = "99999999"
          val sellList = if (buyFutureList.size >= iModel.backTestStep) {
            //如果未来长度大于模型设定的回测天数
            buyFutureList.take(iModel.backTestStep)
          }
          else {
            buyFutureList
          }


          if (sellList.size == 0) {
            //todo 如果是当日推荐的股票，还不存在未来的卖点
            jsonObj.put("step", "0") //间隔的交易日
            jsonObj.put("sellTradeDate", sellTradeDate) //卖出交易日期
            jsonObj.put("winMoney", "0") //盈亏
            jsonObj.put("status", "") //未处理
          }
          else {

            var sell: ModuleHistoryDailyData = null
            var sellFirstWinChangeStr = "失败"
            val step = new AtomicInteger(1) //从买入到卖出间隔多少个交易日，今日买次日卖，至少一个交易日


            sellList.foreach(e => {
              val winChange = new BigDecimal(e.high.toFloat - buy.close.toFloat).divide(new BigDecimal(buy.close), 4, RoundingMode.UP).multiply(new BigDecimal(100))
              if (winChange.compareTo(new BigDecimal(ParseCammandParam.param.wrate)) >= 0
                && sell == null
              ) {
                sell = e
                sellFirstWinChangeStr = s"${sell.trade_date} 【${winChange}，卖出，${step.get()}个交易日】" //成功卖出
                sellTradeDate = sell.trade_date
              }

              if (sell == null) {
                step.incrementAndGet()
              }

            })

            val winMoney = this.earnMoney(step.get(), buy, sell)

            sellFirstWinChangeStr = sellFirstWinChangeStr + s", ${winMoney}"

            if (sell != null) {
              jsonObj.put("status", "成功")
            }
            else {
              jsonObj.put("status", "失败")
            }
            jsonObj.put("step", s"${step.get()}") //间隔的交易日
            jsonObj.put("winMoney", s"${winMoney}") //盈亏
            jsonObj.put("sellTradeDate",s"${sellTradeDate}") //卖出交易日期

          }
        }
        else {
          println(s"${stockCode}, ${stockName}, ${tradedate}, 股票不存在")
        }
      })

      try {
        //todo jsonObjList重新写入文件
        val lines = jsonObjList.map(jsonObj => {
          val l = JSONObject.toJSONString(jsonObj, Feature.LargeObject, Feature.MapSortField)
          l
        }).asJava
        FileUtils.writeLines(f, "UTF-8", lines)
      }
      catch {
        case exception: Exception =>
      }
      
    })
    
  }

  /***
   * 模拟攒钱
   * @param backtestModNameSet
   */
  private def mockWinRate(backtestModNameSet: Set[String]): Unit = {

    new File(ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir).listFiles().filter(f=>backtestModNameSet.contains(f.getName)).foreach(f=>{

      val clsName = f.getName

      val iModel = PassFactory.engineModuleList().filter(_.getClass.getSimpleName.toUpperCase.equals(clsName.toUpperCase)).head

      val lines = new ListBuffer[String]()

      val jsonObjList = FileUtils.readLines(f, "UTF-8").asScala.map(l => {
        val jsonObj = JSONObject.parseObject(l)
        jsonObj
      })

      var moneyWinSum = 0.0 //总盈利
      var moneyFaultSum = 0.0 //总亏损
      val buyDateList = new ListBuffer[String]
      var sumCount = 0
      var winCount = 0

      jsonObjList.foreach(jsonObj=>{
        val stockType = jsonObj.get("stockType").asInstanceOf[String]
        val stockCode = jsonObj.get("stockCode").asInstanceOf[String]
        val stockName = jsonObj.get("stockName").asInstanceOf[String]
        val tradedate = jsonObj.get("tradedate").asInstanceOf[String] //买入日期
        val step = jsonObj.get("step").asInstanceOf[String] //间隔日期
        val winMoney = jsonObj.get("winMoney").asInstanceOf[String] //攒钱
        val status = jsonObj.get("status").asInstanceOf[String]

        buyDateList += tradedate

        val tsStock = Dataset_all_stocks_csv_file.getTsStock(stockCode)
        val name = s"<a href='${tsStock.eastmoneyURL}'>${stockName}</a>"


        if(status.equals("失败")){
          val line = s"${stockType}, ${stockCode}, ${name}, ${tradedate}【买入】, 【失败】 X"
          lines += line
          if(step.toInt >= 10
            || true
          ){
            sumCount = sumCount + 1
            moneyFaultSum = moneyFaultSum + winMoney.toFloat
          }
        }
        else if (status.equals("成功")){
          sumCount = sumCount + 1
          winCount = winCount + 1
          val line = s"${stockType}, ${stockCode}, ${name}, ${tradedate}【买入】, 【成功】"
          lines += line
          moneyWinSum = moneyWinSum + winMoney.toFloat
        }
        else if (StringUtils.isEmpty(status)) {
          val line = s"${stockType}, ${stockCode}, ${name}, ${tradedate}【买入】, 【未交易】"
          lines += line
        }

      })

      val victoryRate = new BigDecimal(winCount).divide(new BigDecimal(sumCount), 2, RoundingMode.UP).floatValue()

      val line = s"${clsName}胜率：${victoryRate}，${iModel.desc()}，" +
        s"攒${new BigDecimal(moneyWinSum).setScale(2, RoundingMode.UP)}，" +
        s"亏${moneyFaultSum}，" +
        s"最大本金${buyDateList.groupBy(e => e).toList.sortBy(_._2.size).reverse.head._2.size}，" +
        s"平均本金${
          new BigDecimal(buyDateList.groupBy(e => e).toList.map(e => e._2.size).sum)
            .divide(new BigDecimal(buyDateList.groupBy(e => e).toList.size), 2, RoundingMode.UP)
            .floatValue()
        }，" +
        s"${buyDateList.groupBy(e => e).toList.size}个交易日，" +
        s"${jsonObjList.size}条"

      lines += line

      println(line)


      Dataset_module_history_rtk_dir.getProperties().put(clsName.toUpperCase, victoryRate.toString)
      Dataset_module_history_rtk_dir.storeProperties()

      //邮件推送
      sendMail(clsName, lines.mkString("<br>\n"))

      //保存为html
      saveHtml(clsName, lines.mkString("<br>\n"))


    })
  }


  /**
   * 模拟攒钱
   *
   * @param step
   * @param buy
   * @param sell
   * @return
   */
  private def earnMoney(step: Integer, buy: ModuleHistoryDailyData, sell: ModuleHistoryDailyData): Float = {

    //todo 模拟本金1万块的赢钱
    val money = 10000.0

    val earnMoney = if (sell != null) {
      if (step == 1) {
        //如果第一个交易日卖出
        val openChange = new BigDecimal(sell.open.toFloat - buy.close.toFloat).divide(new BigDecimal(buy.close.toFloat), 4, RoundingMode.UP).floatValue() * 100
        if (openChange > 1.0) {
          //如果开盘涨幅大于1.0
          money * ( openChange / 100)
        }
        else {
          //如果开盘涨幅小于1.0，则直接挂1.0的卖单
          money * 0.01
        }
      }
      else {
        //如果不是第一个交易日卖出，直接盈利1个点即卖
        money * 0.01
      }

    }
    else {
      -1000.000
    }

    new BigDecimal(earnMoney).setScale(2, RoundingMode.UP).floatValue()
  }



  /**
   * 保存增量分析的结果集
   */
  private def saveIncrementBacktestModuleResult(iModelList: List[IModel]): Unit = {
    iModelList.filter(e=>e.getStockDto()!=null && e.getStockDto().tsStock!=null)
      .groupBy(_.getClass.getSimpleName)
      .foreach(tp2=>{
        val clsName = tp2._1.toUpperCase
        val ls = tp2._2

        val mapList = ls.map(iMod=>{
          val jsonObj = new JSONObject()
          jsonObj.put("stockType", clsName) //模型类型
          jsonObj.put("stockCode", iMod.getStockDto().tsStock.ts_code) //股票代码
          jsonObj.put("stockName", iMod.getStockDto().tsStock.name) //股票名称
          jsonObj.put("tradedate", iMod.getStockDto().tradedate) //交易日期
          jsonObj.put("status", "") //状态

          val key = s"${jsonObj.get("tradedate")}-${jsonObj.get("stockCode")}"
          (key, jsonObj)
        })

        val btResFile = new File(ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir + File.separator + clsName)
        println(s"读取${clsName}结果文件，路径：${btResFile.getAbsolutePath}，${btResFile.exists()}")
        val historyMap = FileUtils.readLines(btResFile, "UTF-8").asScala.map(l=>{
          val jsonObj = JSONObject.parseObject(l)
          val key = s"${jsonObj.get("tradedate")}-${jsonObj.get("stockCode")}"
          (key, jsonObj)
        })
        val historyMapKeySet = historyMap.map(_._1)

        mapList.filter(e=> !historyMapKeySet.contains(e._1)).foreach(e=>{
          historyMap += e
        })

        val btList = historyMap.toList.sortBy(_._1).reverse.map(_._2).map(jsonObj=>{
          val e = JSONObject.toJSONString(jsonObj, Feature.LargeObject, Feature.MapSortField)
          e
        }).asJava

        FileUtils.writeLines(btResFile, btList)
        println(s"${clsName}模型回测结果重新写入路径:${btResFile.getAbsolutePath}")

      })
  }

  /** *
   * 保存全量分析的结果集
   */
  private def saveFullBacktestModuleResult(iModelList: List[IModel]): Unit = {

    iModelList.filter(e=>e.getStockDto()!=null && e.getStockDto().tsStock!=null)
      .groupBy(_.getClass.getSimpleName)
      .foreach(tp2=>{
        val clsName = tp2._1.toUpperCase
        val ls = tp2._2

        val btList = ls.map(iMod=>{
            val map = new util.HashMap[String, String]()
            map.put("stockType", clsName) //模型类型
            map.put("stockCode", iMod.getStockDto().tsStock.ts_code) //股票代码
            map.put("stockName", iMod.getStockDto().tsStock.name) //股票名称
            map.put("tradedate", iMod.getStockDto().tradedate) //交易日期
            map.put("status", "") //状态
            map
          }).sortBy(m=>{
            s"${m.get("tradedate")}-${m.get("stockCode")}"
          })
          .reverse
          .map(m => {
            val l = JSONObject.toJSONString(m, Feature.LargeObject, Feature.MapSortField)
            l
          }).asJava

        val btResPath = ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir + File.separator + clsName
        FileUtils.writeLines(new File(btResPath), btList)
        println(s"${clsName}模型回测结果写入路径:${btResPath}")

    })
  }

  private def saveHtml(clsName: String, htmlContent: String) = {
    try {
      val html =
        s"""
           |<!DOCTYPE html>
           |<html lang="en">
           |<head>
           |    <meta charset="UTF-8">
           |    <meta name="viewport" content="width=device-width, initial-scale=1.0">
           |    <title>${clsName}</title>
           |</head>
           |<body>
           |${htmlContent}
           |</body>
           |</html>
           |""".stripMargin
      val htmlFile = new File(ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir + File.separator + "html" + File.separator + s"${clsName}.html")
      println(s"保存${htmlFile.getAbsolutePath}")
      FileUtils.writeStringToFile(htmlFile, html, Charset.forName("UTF-8"))
    }
    catch {
      case exception: Exception => exception.printStackTrace()
    }
  }

  private def sendMail(clsName: String, htmlContent: String) = {
    try {
      val mailAddress = "513283439@qq.com"
      val tradeDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date)
      SendMail.sendSimpleEmail(mailAddress, mailAddress, s"【${clsName}】${tradeDate}【backtest】【${ParseCammandParam.param.wrate} 】", htmlContent)
    }
    catch {
      case exception: Exception => exception.printStackTrace()
    }
  }

}
