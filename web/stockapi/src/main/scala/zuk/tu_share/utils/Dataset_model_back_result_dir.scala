package zuk.tu_share.utils

import com.alibaba.fastjson2.JSONObject
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import org.springframework.web.method.annotation.ModelFactory
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.module.{MA11_Model, MA9_2_Model}
import zuk.tu_share.pass.PassFactory

import java.io.File
import java.util.concurrent.ConcurrentHashMap
import scala.beans.BeanProperty
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

/***
 * 模型回测数据
 */
class ModelBackResultDto {
  @BeanProperty var sellTradeDate: String = ""  //卖出日期
  @BeanProperty var status: String = ""         //回测状态
  @BeanProperty var step: String = ""           //回测第几天
  @BeanProperty var stockCode: String = ""      //股票代码
  @BeanProperty var stockName: String = ""      //股票名称
  @BeanProperty var stockType: String = ""      //模型类型
  @BeanProperty var tradedate: String = ""      //购买日期
}

/***
 * 获取模型回测结果
 */
object Dataset_model_back_result_dir {

  private val modelBackResultMap = new ConcurrentHashMap[String, List[ModelBackResultDto]]()

  def getModelBackResultMap = {
    init()
    modelBackResultMap
  }

  private def init(): Unit = synchronized {
    if(modelBackResultMap.size() > 0){
      return
    }
    val modelClsNameSet: Set[String] = Array(
      classOf[MA11_Model].getSimpleName, //添加指定模型回测结果
      classOf[MA9_2_Model].getSimpleName
    ).toSet.map(_.toUpperCase)

    new File(ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir)
      .listFiles()
      .filter(f=>f.isFile && modelClsNameSet.contains(f.getName.toUpperCase))
      .foreach(f=>{
        try {
          val path = f.getAbsolutePath
          val modName = f.getName
          println(s"加载模型回测结果路径:${path}")
          val lines = FileUtils.readLines(f, "UTF-8")
          val dtoList = lines.asScala.filter(l=>StringUtils.isNotBlank(l))
            .map(line=>{
              val jsonObj = JSONObject.parseObject(line)
              val dto = new ModelBackResultDto
              dto.status = jsonObj.getString("status")
              dto.stockCode = jsonObj.getString("stockCode")
              dto.stockName = jsonObj.getString("stockName")
              dto.stockType = jsonObj.getString("stockType")
              dto.tradedate = jsonObj.getString("tradedate")
              dto
            })

          modelBackResultMap.put(modName.toUpperCase, dtoList.toList)

        }
        catch {
          case exception: Exception => exception.printStackTrace()
        }
      })

  }

}
