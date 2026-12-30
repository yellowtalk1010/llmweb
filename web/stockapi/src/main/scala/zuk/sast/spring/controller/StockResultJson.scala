package zuk.sast.spring.controller

import java.io.File
import java.util
import scala.beans.BeanProperty

case class StockResultJson(){

  @BeanProperty var file: File = null
  @BeanProperty var fileName: String = ""
  @BeanProperty var eastmoneyURL: String = "" //东方财富地址
  @BeanProperty var conceptURL: String = ""   //东方财务概念地址
  @BeanProperty var zjlxURL: String = ""      //东方财务资金流向地址

  @BeanProperty var area: String = ""
  @BeanProperty var modDesc: String = ""
  @BeanProperty var ts_code: String = ""
  @BeanProperty var turnoverRate: String = "" //换手率（活跃度）
  @BeanProperty var name: String = ""

  @BeanProperty var limitUp: String = ""
  @BeanProperty var industry: String = ""
  @BeanProperty var limitDown: String = ""
  @BeanProperty var modWinRate: String = ""
  @BeanProperty var modClsName: String = ""

  @BeanProperty var upperShadow: String = "" //上影线警告

  @BeanProperty var attention: String = "" //是否关注
  @BeanProperty var buy: String = "" //是否购买
  @BeanProperty var eliminate: String = "" //是否淘汰

  @BeanProperty var remark: String = "" //备注
  @BeanProperty var concept: String = ""//股票的概念和板块
  @BeanProperty var topInstitutions: String = ""//龙虎榜信息
  
  @BeanProperty var historyHitCount: Int = 0 //历史出现过的次数

  @BeanProperty var similartyDesc: String = "" //引擎计算的相似度数据
  @BeanProperty var similarity: String = "" //相似度胜率信息
  @BeanProperty var tradeDate: String = "" //交易日期
  
  @BeanProperty var hotSectors: String = "" //热点板块
  @BeanProperty var coolSectors: String = "" //冰点板块

  /***
   *
   */
  @BeanProperty var descList: java.util.List[String] = new util.ArrayList[String]()

  @BeanProperty var analysisForAI: String = "" //AI分析结果
}

