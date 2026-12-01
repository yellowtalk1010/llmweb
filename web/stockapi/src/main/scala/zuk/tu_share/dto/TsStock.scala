package zuk.tu_share.dto

import java.math
import scala.beans.BeanProperty
import java.math.BigDecimal
import java.math.RoundingMode

trait TsCodeBoard {

  /***
   * 计算股票所在板块的名称
   * 
   * @param tsCode
   * @return
   */
  def getBoardName(tsCode: String): String = this.getBoard(tsCode)._1

  /***
   * 计算股票所在板块的涨跌幅
   * @param tsCode
   * @return
   */
  def getLimitRatio(tsCode: String): BigDecimal = this.getBoard(tsCode)._2
  
  /***
   * 根据股票代码计算股票所在板块
   * @param tsCode
   * @return
   */
  private def getBoard(tsCode: String): Tuple2[String, BigDecimal] = {
    if(tsCode.startsWith("688")) {
      new Tuple2[String, BigDecimal]("科创板", new BigDecimal(0.2))
    }
    else if(tsCode.startsWith("300") || tsCode.startsWith("301")) {
      new Tuple2[String, BigDecimal]("创业板", new BigDecimal(0.2))
    } 
    else if (tsCode.startsWith("600") 
      || tsCode.startsWith("601")
      || tsCode.startsWith("603") 
      || tsCode.startsWith("605")){
      new Tuple2[String, BigDecimal]("沪市主板", new BigDecimal(0.1))
    } 
    else if (tsCode.startsWith("000") 
      || tsCode.startsWith("001")
      || tsCode.startsWith("002") 
      || tsCode.startsWith("003")) {
      new Tuple2[String, BigDecimal]("深市主板", new BigDecimal(0.1))
    }
    else if (tsCode.startsWith("920") 
      || tsCode.startsWith("8") 
      || tsCode.startsWith("4")) {
      new Tuple2[String, BigDecimal]("北交所", new BigDecimal(0.1))
    }
    else {
      new Tuple2[String, BigDecimal]("未知板块", math.BigDecimal.ZERO)
    }
  }
  
}

/***
 * tuShare 股票信息
 *
 * @param ts_code tushare股票代码
 */
class TsStock(@BeanProperty var ts_code: String) extends TsCodeSplit{
  
  splitTsCode(this.ts_code)

  @BeanProperty var symbol: String = _      //股票代码
  @BeanProperty var name: String = _        //名称
  @BeanProperty var area: String = _        //地域
  @BeanProperty var industry: String = _    //所属行业
  @BeanProperty var market: String = _      //市场类型（主板/创业板/科创板/CDR）

  @BeanProperty var eastmoneyURL = ""     //东方财富跳转url
  @BeanProperty var conceptURL = ""       //东方财富股票所属概念url
  @BeanProperty var zjlxURL = ""          //东方财务资金流向url

  //这里相当于创建类时的初始化
  this.splitTsCode(ts_code)
  this.eastmoneyURL = createEastmoneyURL()
  this.conceptURL = createConceptURL()
  this.zjlxURL = create_ZJLX_URL()

  def this() = {
    this("")
    name = ""
  }

//  def this(@BeanProperty stockCode: String) = {
//    this()
//    this.ts_code = stockCode
//    super.splitTsCode(ts_code)
//    this.eastmoneyURL = createEastmoneyURL()
//    this.conceptURL = createConceptURL()
//  }

  def this(@BeanProperty stockCode: String,
           @BeanProperty stockName: String) = {
    this(stockCode)
    this.name = stockName
  }

//  /***
//   * 更新最新名字
//   * @return
//   */
//  def lastestName(): TsStock = {
//    val optStock = TushareAllStocks.getTsStock(this.ts_code)
//    if(!optStock.isEmpty){
//      this.name = optStock.get.name
//    }
//    this
//  }

  private def createEastmoneyURL() = {
    try {
      this.eastmoneyURL = if (s_SZ_or_SH.toUpperCase.contains("BJ")) {
        s"https://quote.eastmoney.com/${s_SZ_or_SH}/${s_0}.html"
      }
      else {
        s"https://quote.eastmoney.com/${s_SZ_or_SH}${s_0}.html"
      }
    }
    catch {
      case exception: Exception =>
    }
    this.eastmoneyURL
  }

  private def createConceptURL() = {
    try {
      val code = s"${s_SZ_or_SH}${s_0}"
      this.conceptURL = s"https://emweb.securities.eastmoney.com/pc_hsf10/pages/index.html?type=web&code=${code}&color=b#/hxtc/tcxq"
    }
    catch {
      case exception: Exception =>
    }
    this.conceptURL
  }
  
  private def create_ZJLX_URL() = {
    try {
      this.zjlxURL = s"https://data.eastmoney.com/zjlx/${s_0}.html"
    }
    catch {
      case exception: Exception =>
    }
    this.zjlxURL
  }



}

