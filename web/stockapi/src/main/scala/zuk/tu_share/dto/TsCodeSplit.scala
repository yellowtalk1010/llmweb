package zuk.tu_share.dto

import org.apache.commons.lang3.StringUtils

import scala.beans.BeanProperty

trait TsCodeSplit extends TsCodeBoard{

  @BeanProperty var s_0: String = "" //000001.SZ中的000001
  @BeanProperty var s_SZ_or_SH: String = "" //000001.SZ中的SZ
  @BeanProperty var boardName: String = "" //股票所在板块名称

  /***
   * 将ts_code拆分为000001和SZ
   */
  def splitTsCode(ts_code: String): Unit = {
    try {
      if (StringUtils.isNotBlank(ts_code)) {
        val splits = ts_code.split("\\.")
        if (splits.size == 2) {
          s_0 = splits(0)
          s_SZ_or_SH = splits(1)
        }
        
        this.boardName = super.getBoardName(ts_code)
      }  
    }
    catch {
      case exception: Exception => exception.printStackTrace()
    }
    
  }

}
