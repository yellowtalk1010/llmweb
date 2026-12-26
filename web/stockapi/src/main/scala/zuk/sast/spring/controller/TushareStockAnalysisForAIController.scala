package zuk.sast.spring.controller

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.{GetMapping, RequestMapping, RestController}
import zuk.sast.spring.controller.llm_ai_task.Task_AnalysisStockForAI_ServiceImpl
import zuk.tu_share.utils.Dataset_all_stocks_csv_file

import java.util

@RestController
@RequestMapping(value=Array("stockAnalysisForAI"))
class TushareStockAnalysisForAIController {

  private val log = LoggerFactory.getLogger(classOf[TushareStockAnalysisForAIController])

  @Autowired
  val task_AnalysisStockForAI_ServiceImpl: Task_AnalysisStockForAI_ServiceImpl = null

  /**
   * 龙虎榜机构交易单
   * top_inst
   */
  @GetMapping(value=Array("add"))
  def add(stockCode: String): util.Map[String, Object] = {

    val tsStock = Dataset_all_stocks_csv_file.getTsStock(stockCode)
    if(!tsStock.name.contains("未知")){
      task_AnalysisStockForAI_ServiceImpl.addTask(stockCode)
    }
    val map = new util.HashMap[String, Object]()
    map.put("code", s"success")
    map.put("time", s"${System.currentTimeMillis()}")
    map
  }


}

