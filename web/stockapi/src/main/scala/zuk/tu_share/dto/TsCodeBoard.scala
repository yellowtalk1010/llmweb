package zuk.tu_share.dto

import java.math
import java.math.BigDecimal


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