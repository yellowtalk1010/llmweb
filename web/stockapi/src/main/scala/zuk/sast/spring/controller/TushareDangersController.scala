package zuk.sast.spring.controller

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.{GetMapping, PostMapping, RequestMapping, RestController}

import java.util
import scala.beans.BeanProperty
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

private case class DangersStockDto(
                            @BeanProperty stockCode: String,     //股票代码
                            @BeanProperty stockName: String,     //股票名称
                            @BeanProperty dangersDesc: String,   //股票高危描述
                            @BeanProperty createtime: String      //创建时间
                          )

/***
 * 获取收藏的页面
 */
@RestController
@RequestMapping(value = Array("dangers"))
@Component
class TushareDangersController {

  private val log = LoggerFactory.getLogger(classOf[TusharePagesController])
  
  @GetMapping(value = Array("list"))
  def getList(): util.Map[String, Object] = {
    
    val list = ListBuffer[DangersStockDto]()

    val result = new util.HashMap[String, Object]()
    result.put("data", list.asJava)
    result.put("code", "success")
    result
  }

  @PostMapping(value = Array("update"))
  def update(stockCode: String, dangersDesc: String): util.Map[String, Object] = {
    val result = new util.HashMap[String, Object]()
    result
  }


  @GetMapping(value = Array("delete"))
  def delete(stockCode: String): util.Map[String, Object] = {
    val result = new util.HashMap[String, Object]()
    result
  }

}
