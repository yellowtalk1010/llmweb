package zuk.sast.spring.controller

import org.apache.commons.lang3.StringUtils
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.{GetMapping, PostMapping, RequestBody, RequestMapping, RestController}
import zuk.sast.spring.controller.llm_ai_task.{Task_AnalysisStockForAI, Task_AnalysisStockForAI_ServiceImpl}
import zuk.token.providers.llm_ai_tasks.ITask
import zuk.tu_share.utils.Dataset_all_stocks_csv_file

import java.util
import scala.beans.BeanProperty
import scala.jdk.CollectionConverters.*


class UpdateDto {
  @BeanProperty var stockCode: String = ""
  @BeanProperty var llmType: String = ""
  @BeanProperty var result: String = ""
}

@RestController
@RequestMapping(value=Array("stockAnalysisForAI"))
class TushareStockAnalysisForAIController {

  private val log = LoggerFactory.getLogger(classOf[TushareStockAnalysisForAIController])

  @Autowired
  val task_AnalysisStockForAI_ServiceImpl: Task_AnalysisStockForAI_ServiceImpl = null

  @PostMapping(value = Array("update"))
  def update(@RequestBody updateDto: UpdateDto):  util.Map[String, Object] = {
    val response = new util.HashMap[String, Object]()
    response.put("code", s"success")
    response.put("time", s"${System.currentTimeMillis()}")
    response
  }

  @GetMapping(value = Array("llms"))
  def llms():  util.Map[String, Object] = {
    val map = new util.HashMap[String, Object]()
    val llms = Array("deepseek", "chatgpt", "grok", "豆包").toList.asJava
    map.put("llms", llms)
    val response = new util.HashMap[String, Object]()
    response.put("code", s"success")
    response.put("time", s"${System.currentTimeMillis()}")
    response.put("data", map)
    response
  }

  @GetMapping(value=Array("getContent"))
  def getContent(stockCode: String, llmType: String): util.Map[String, Object] = {

    val response = new util.HashMap[String, Object]()
    response.put("code", s"success")
    response.put("time", s"${System.currentTimeMillis()}")

    val map = new util.HashMap[String, Object]()


    val task = getTask(stockCode)

    val prompt = task.chatContent //提示词
    map.put("prompt", prompt)

    val resultLines = task_AnalysisStockForAI_ServiceImpl.selectTaskResult(stockCode, true)
    map.put("llmResult", resultLines.mkString("\n"))
    map.put("llmResultId", task.id)

    response.put("data", map)

    response
  }

  private def getTask(stockCode: String): ITask = {
    val task = new Task_AnalysisStockForAI()
    task.stockCode = stockCode
    task.stockName = Dataset_all_stocks_csv_file.getTsStock(stockCode).name
    task.eastMoneyURL = Dataset_all_stocks_csv_file.getTsStock(stockCode).eastmoneyURL
    task.taskId = stockCode
    task.id = stockCode
    task.chatContent = task.createPrompt()
    task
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

