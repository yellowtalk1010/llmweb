package zuk.sast.spring.controller

import org.apache.commons.lang3.StringUtils
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.{GetMapping, PostMapping, RequestBody, RequestMapping, RestController}
import zuk.tu_share.utils.{DangersStockDto, Dataset_all_stocks_csv_file, Dataset_dangers_stock_dir}

import java.util
import scala.beans.BeanProperty
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*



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
    
    val list = Dataset_dangers_stock_dir.dangersStockDtoList.asJava

    val result = new util.HashMap[String, Object]()
    result.put("data", list)
    result.put("code", "success")
    result
  }

  @PostMapping(value = Array("update"))
  def update(@RequestBody dangersStockDto: DangersStockDto): util.Map[String, Object] = {

    if(StringUtils.isNotBlank(dangersStockDto.stockCode) && StringUtils.isNotBlank(dangersStockDto.dangersDesc)){
      Dataset_dangers_stock_dir.update(dangersStockDto.stockCode.trim, dangersStockDto.dangersDesc)
    }

    val result = new util.HashMap[String, Object]()
    result.put("code", "success")
    result
  }


}
