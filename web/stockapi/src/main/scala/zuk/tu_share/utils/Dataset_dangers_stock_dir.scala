package zuk.tu_share.utils

import com.alibaba.fastjson2.JSONObject
import com.alibaba.fastjson2.JSONWriter.Feature
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import zuk.tu_share.ParseCammandParam

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import scala.beans.BeanProperty
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

case class DangersStockDto() {
  @BeanProperty var stockCode: String = "" //股票代码
  @BeanProperty var stockName: String = "" //股票名称
  @BeanProperty var dangersDesc: String = "" //股票高危描述
  @BeanProperty var createtime: String = "" //创建时间
}

/***
 *
 */
object Dataset_dangers_stock_dir {

  val dangersStockDtoList = new ListBuffer[DangersStockDto]()
  init()

  /***
   * 初始化高风险代码
   */
  private def init(): Unit = synchronized {
    val file = new File(ParseCammandParam.param.datasetInfo.dangers_stock_file)
    if(!file.exists()){
      println(s"高风险代码路径文件：${file.getAbsolutePath}，不存在")
      System.exit(1)
    }
    dangersStockDtoList.clear()
    FileUtils.readLines(file, "UTF-8").asScala.filter(StringUtils.isNotBlank(_)).foreach(line=>{
      try {
        val jsonObj = JSONObject.parseObject(line)
        val dto = DangersStockDto()
        dto.stockCode = jsonObj.get("stockCode").asInstanceOf[String]
        dto.stockName = jsonObj.get("stockName").asInstanceOf[String]
        dto.dangersDesc = jsonObj.get("dangersDesc").asInstanceOf[String]
        dto.createtime = jsonObj.get("createtime").asInstanceOf[String]
        dangersStockDtoList += dto
      }
      catch {
        case exception: Exception => exception.printStackTrace()
      }
    })
  }

  private def getCreatetime: String = {
    val simpleDateFormat = new SimpleDateFormat("yyyyMMdd")
    simpleDateFormat.format(new Date())
  }

  /***
   * 修改/新增高风险代码
   *
   * @param stockCode
   * @param desc
   */
  def update(stockCode: String, desc: String): Unit = synchronized {
    if(dangersStockDtoList.filter(_.stockCode.equals(stockCode)).size > 0){
      dangersStockDtoList.filter(_.stockCode.equals(stockCode)).foreach(dto=>{
        dto.stockName = Dataset_all_stocks_csv_file.getTsStock(dto.stockCode).name
        dto.dangersDesc = desc
        dto.createtime = getCreatetime
      })
    }
    else {
      val dto = DangersStockDto()
      dto.stockCode = stockCode
      dto.stockName = Dataset_all_stocks_csv_file.getTsStock(dto.stockCode).name
      dto.dangersDesc = desc
      dto.createtime = getCreatetime
      dangersStockDtoList += dto
    }

    val lines = dangersStockDtoList.groupBy(_.stockCode).map(_._2.head).toList.sortBy(_.stockCode).map(dto=>{
      val line = JSONObject.toJSONString(dto, Feature.LargeObject)
      line
    }).asJava
    FileUtils.writeLines(new File(ParseCammandParam.param.datasetInfo.dangers_stock_file), lines)
    println("保存高风险代码文件")
    init()
  }

  def getDangersDesc(stockCode: String): String = {
    val size = dangersStockDtoList.filter(_.stockCode.equals(stockCode)).size
    if(size > 0){
      "退市高风险"
    }
    else {
      ""
    }
  }

}
