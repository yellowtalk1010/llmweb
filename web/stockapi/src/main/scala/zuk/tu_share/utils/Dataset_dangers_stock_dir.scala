package zuk.tu_share.utils

import com.alibaba.fastjson2.JSONObject
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import zuk.tu_share.ParseCammandParam

import java.io.File
import scala.beans.BeanProperty
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

case class DangersStockDto(@BeanProperty stockCode: String,     //股票代码
                           @BeanProperty stockName: String,     //股票名称
                           @BeanProperty dangersDesc: String,   //股票高危描述
                           @BeanProperty createtime: String      //创建时间
                          )

/***
 *
 */
object Dataset_dangers_stock_dir {

  val dangersStockDtoList = new ListBuffer[DangersStockDto]()
  init()

  private def init(): Unit = {
    val file = new File(ParseCammandParam.param.datasetInfo.dangers_stock_file)
    if(!file.exists()){
      println(s"高风险代码路径文件：${file.getAbsolutePath}，不存在")
      System.exit(1)
    }
    FileUtils.readLines(file, "UTF-8").asScala.filter(StringUtils.isNotBlank(_)).foreach(line=>{
      try {
        val jsonObj = JSONObject.parseObject(line)
        val dto = DangersStockDto(
          jsonObj.get("stockCode").asInstanceOf[String],
          jsonObj.get("stockName").asInstanceOf[String],
          jsonObj.get("dangersDesc").asInstanceOf[String],
          jsonObj.get("createtime").asInstanceOf[String]
        )
        dangersStockDtoList += dto
      }
      catch {
        case exception: Exception => exception.printStackTrace()
      }
    })
  }


}
