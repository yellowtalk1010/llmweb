package zuk.sast.spring.controller

import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.{GetMapping, PostMapping, RequestBody, RequestMapping, RestController}
import zuk.sast.spring.controller.llm_ai_task.{Task_AnalysisStockForAI, Task_AnalysisStockForAI_ServiceImpl}
import zuk.token.providers.llm_ai_tasks.ITask
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.utils.Dataset_all_stocks_csv_file

import java.io.File
import java.text.SimpleDateFormat
import java.util
import java.util.Date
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
  val stock_analysis_llm = "stock_analysis_llm"
  val llmTypes = List("deepseek", "chatgpt", "grok", "豆包")

  @PostMapping(value = Array("update"))
  def update(@RequestBody updateDto: UpdateDto):  util.Map[String, Object] = {
    val response = new util.HashMap[String, Object]()
    response.put("code", s"success")
    response.put("time", s"${System.currentTimeMillis()}")
    val file = createFile(createId(updateDto.llmType, updateDto.stockCode))
    log.info(s"写入结果到文件中:${file.getAbsolutePath}")
    FileUtils.writeLines(file, updateDto.result.split("\n").toList.asJava)
    response
  }

  @GetMapping(value = Array("llms"))
  def llms():  util.Map[String, Object] = {
    val map = new util.HashMap[String, Object]()
    map.put("llms", llmTypes.asJava)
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

    val task = getTask(stockCode)
    val prompt = task.chatContent //提示词

    val file = createFile(createId(llmType, stockCode))
    if(file.exists()){
      val lines = FileUtils.readLines(file, "UTF-8")

      val map = new util.HashMap[String, Object]()
      map.put("prompt", prompt)

//      val resultLines = task_AnalysisStockForAI_ServiceImpl.selectTaskResult(stockCode, true)
      val resultLines = FileUtils.readLines(file, "UTF-8").asScala
      map.put("llmResult", resultLines.mkString("\n"))
      map.put("llmResultId", file.getName)

      response.put("data", map)
    }
    else {
      val map = new util.HashMap[String, Object]()
      map.put("prompt", prompt)

      response.put("data", map)
    }


    response
  }

  /**8
   *
   * 获取文件名称
   *
   * @param llmType
   * @param stockCode
   * @return
   */
  private def createId(llmType: String, stockCode: String): String = {
    val sdf = new SimpleDateFormat("yyyyMMdd")
    val strDate = sdf.format(new Date())
    val id = s"${strDate}-${stockCode}-${llmType}"
    id
  }

  private def createFile(id: String): File = {
    val file = new File(s"${ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir}/${stock_analysis_llm}/${id}.txt")
    file
  }

  /**
   * 获取llm的结果
   *
   * @param llmType
   * @param stockCode
   * @return
   */
  private def getLLMResult(llmType: String, stockCode: String): List[String] = {
    val id = createId(llmType, stockCode)
    val file = createFile(id)
    log.info(s"获取文件${file.getAbsolutePath}, ${file.exists()}")
    if(file.exists()){
      val lines = FileUtils.readLines(file, "UTF-8")
      lines.asScala.toList
    }
    else {
      List.empty
    }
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

    val strDate = new SimpleDateFormat("yyyyMMdd").format(new Date())
    val id = s"${strDate}-${stockCode}"
    val files = new File(s"${ParseCammandParam.param.engineInfo.MODEL_BACK_TEST_RESULT_dir}/${stock_analysis_llm}")
      .listFiles()
      .filter(_.getName.startsWith(id))
    if(files.size>0){
      val llmType = llmTypes.filter(files.head.getName.contains(_)).head
      val lastLine = FileUtils.readLines(files.head, "UTF-8").asScala.filter(StringUtils.isNotBlank(_)).last
       s"【${llmType}分析，${lastLine.substring(lastLine.indexOf("买："))}】"
    }
    else {
      "【AI分析未完成】"
    }

//    val lines = task_AnalysisStockForAI_ServiceImpl.selectTaskResult(stockCode)
//    if(lines.size > 0){
//      val lastLine = lines.filter(StringUtils.isNotBlank(_)).last
//      "AI分析" + lastLine.replaceAll("FINISHED", "")
//    }
//    else {
//      "AI分析未完成"
//    }

  }


}

