package zuk.sast.spring.controller.llm_ai_task

import jakarta.annotation.PostConstruct
import org.apache.commons.io.FileUtils
import org.springframework.stereotype.Component
import zuk.token.TaskHandleFactory
import zuk.tu_share.utils.Dataset_all_stocks_csv_file

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

@Component
class Task_AnalysisStockForAI_ServiceImpl extends ITaskService {

  val map = new ConcurrentHashMap[String, List[String]]()

  override def taskName: String = "ai_stock_analysis"

  /** *
   * 创建任务id
   *
   * @param stockCode
   * @return
   */
  private def createTaskIdBySelf(stockCode: String): String = {
    val sdf = new SimpleDateFormat("yyyyMMdd")
    val taskid = taskName +"_" + sdf.format(new Date()) + "_" + stockCode.replaceAll("\\.", "_")
    taskid
  }

  @PostConstruct
  def init(): Unit = {
//    Dataset_all_stocks_csv_file.getTsStockList.take(10).foreach(e=>{
//      addTask(e.ts_code)
//    })
  }

  /***
   * 添加股票分析的任务
   *
   * @param stockCode
   */
  def addTask(stockCode: String): Unit = {
    val task = new Task_AnalysisStockForAI
    task.stockCode = stockCode
    task.stockName = Dataset_all_stocks_csv_file.getTsStock(stockCode).name
    task.eastMoneyURL = Dataset_all_stocks_csv_file.getTsStock(stockCode).eastmoneyURL
    task.taskId = this.createTaskId(stockCode)
    task.chatContent = task.createPrompt()

    //todo 加入任务处理队列
    TaskHandleFactory.TASK_QUEUE.push(task)
  }

  /***
   * 查询股票分析的结果
   *
   * @param stockCode
   * @return
   */
  def selectTaskResult(stockCode: String): List[String] = {

    if(map.get(stockCode)!=null){
      map.get(stockCode)
    }
    else {

      val taskId = this.createTaskIdBySelf(stockCode)
      val list = new ListBuffer[String]
      new File(task_ai).listFiles().filter(_.isFile).foreach(f => {
        val lines = FileUtils.readLines(f, "UTF-8")
        if (lines.asScala.filter(_.contains(taskId)).size > 0) {
          list ++= lines.asScala
          map.put(stockCode, list.toList)
        }
      })
      if (list.size == 0) {
        addTask(stockCode)
      }
      list.toList
    }

  }

  /** *
   * 任务结果处理
   *
   * @return
   */
  override def handleTaskResult(): Unit = {
    //todo 过期日期直接删除
  }

}
