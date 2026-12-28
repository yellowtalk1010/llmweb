package zuk.sast.spring.controller

import org.apache.commons.lang3.StringUtils
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.{GetMapping, RequestMapping, RestController}
import zuk.sast.spring.controller.llm_ai_task.{Task_AnalysisStockForAI, Task_AnalysisStockForAI_ServiceImpl}
import zuk.tu_share.utils.Dataset_all_stocks_csv_file

import java.util

@RestController
@RequestMapping(value=Array("stockAnalysisForAI"))
class TushareStockAnalysisForAIController {

  private val log = LoggerFactory.getLogger(classOf[TushareStockAnalysisForAIController])

  @Autowired
  val task_AnalysisStockForAI_ServiceImpl: Task_AnalysisStockForAI_ServiceImpl = null

  @GetMapping(value=Array("getContent"))
  def getContent(stockCode: String): util.Map[String, Object] = {

    val map = new util.HashMap[String, Object]()
    map.put("code", s"success")
    map.put("time", s"${System.currentTimeMillis()}")

    val markdown = task_AnalysisStockForAI_ServiceImpl.selectTaskResult(stockCode, true)
    map.put("llmResult", markdown)

    val task = new Task_AnalysisStockForAI()
    task.stockCode = stockCode
    task.stockName = Dataset_all_stocks_csv_file.getTsStock(stockCode).name
    task.eastMoneyURL = Dataset_all_stocks_csv_file.getTsStock(stockCode).eastmoneyURL
    task.taskId = stockCode
    task.id = stockCode
    task.chatContent = task.createPrompt()
    val promptLines = task.chatContent.split("\n").toList

    map.put("promptLines", promptLines.mkString("\n"))

    map
  }

  /***
   * 获取结果
   *
   * @param stockCode
   * @return
   */
  def getResult(stockCode: String): String = {
    val lines = task_AnalysisStockForAI_ServiceImpl.selectTaskResult(stockCode)
    if(lines.size > 0){
      val lastLine = lines.filter(StringUtils.isNotBlank(_)).last
      "AI分析" + lastLine.replaceAll("FINISHED", "")
    }
    else {
      "AI分析未完成"
    }

  }


}

