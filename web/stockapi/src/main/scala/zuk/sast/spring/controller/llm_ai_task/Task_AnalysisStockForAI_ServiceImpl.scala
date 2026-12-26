package zuk.sast.spring.controller.llm_ai_task

import jakarta.annotation.PostConstruct
import org.springframework.stereotype.Component
import zuk.token.TaskHandleFactory
import zuk.tu_share.utils.Dataset_all_stocks_csv_file

import java.text.SimpleDateFormat
import java.util.Date
import scala.collection.mutable.ListBuffer

@Component
class Task_AnalysisStockForAI_ServiceImpl extends ITaskService {

  val stockCodeList = new ListBuffer[String]()

  override def taskName: String = "ai_stock_analysis"

  /** *
   * 创建任务id
   *
   * @param stockCode
   * @return
   */
  override def createTaskId(stockCode: String): String = {
    val sdf = new SimpleDateFormat("yyyyMMdd")
    val taskid = taskName +"_" + sdf.format(new Date()) + "_" + stockCode.replaceAll("\\.", "_")
    taskid
  }

  @PostConstruct
  def init(): Unit = {

  }

  def handleTask(stockCode: String): Unit = {
    val task = new Task_AnalysisStockForAI
    task.stockCode = stockCode
    task.stockName = Dataset_all_stocks_csv_file.getTsStock(stockCode).name
    task.eastMoneyURL = Dataset_all_stocks_csv_file.getTsStock(stockCode).eastmoneyURL
    task.taskId = this.createTaskId(stockCode)

    //todo 加入任务处理队列
    TaskHandleFactory.TASK_QUEUE.push(task)
  }

  /** *
   * 任务结果处理
   *
   * @return
   */
  override def handleTaskResult(): Unit = {
    //todo 无需处理直接手动删除
  }

}
