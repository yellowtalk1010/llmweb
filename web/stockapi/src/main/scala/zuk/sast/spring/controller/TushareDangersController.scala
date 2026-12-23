package zuk.sast.spring.controller

import org.apache.commons.lang3.StringUtils
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.*
import zuk.tu_share.utils.{DangersStockDto, Dataset_all_stocks_csv_file, Dataset_dangers_stock_dir}

import java.util
import scala.beans.BeanProperty
import scala.jdk.CollectionConverters.*

class TushareDangersControllerDto extends DangersStockDto {
  @BeanProperty var eastMoneyURL: String = "" //东方财富URL
}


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
    
    val list = Dataset_dangers_stock_dir.dangersStockDtoList.map(dto=>{

      val tushareDangersControllerDto = new TushareDangersControllerDto
      tushareDangersControllerDto.stockCode = dto.stockCode
      tushareDangersControllerDto.createtime = dto.createtime
      tushareDangersControllerDto.dangersDesc = dto.dangersDesc

      val tsStock = Dataset_all_stocks_csv_file.getTsStock(dto.stockCode)
      tushareDangersControllerDto.eastMoneyURL = tsStock.eastmoneyURL
      tushareDangersControllerDto.stockName = tsStock.name

      tushareDangersControllerDto
    }).asJava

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
