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
  val timesMap = new ConcurrentHashMap[String, Integer]() //最多重试3次

  override def taskName: String = "ai_stock_analysis"

  /** *
   * 创建任务id
   *
   * @param stockCode
   * @return
   */
  def createTaskId(stockCode: String): String = {
    val sdf = new SimpleDateFormat("yyyyMMdd")
    val taskid = taskName +"_" + sdf.format(new Date()) + "_" + stockCode.replaceAll("\\.", "_")
    taskid
  }

  @PostConstruct
  def init(): Unit = {
//    Dataset_all_stocks_csv_file.getTsStockList.take(1).foreach(e=>{
//      addTask(e.ts_code)
//    })
  }

  /***
   * 添加股票分析的任务
   *
   * @param stockCode
   */
  def addTask(stockCode: String): Unit = synchronized {

    map.put(stockCode, List.empty)
    timesMap.put(stockCode, 0)

    map.asScala.filter(_._2.size == 0).foreach(tp2=>{
      val stockCode = tp2._1
      if(timesMap.get(stockCode) < 1 ){

        val task = new Task_AnalysisStockForAI
        task.stockCode = stockCode
        task.stockName = Dataset_all_stocks_csv_file.getTsStock(stockCode).name
        task.eastMoneyURL = Dataset_all_stocks_csv_file.getTsStock(stockCode).eastmoneyURL
        task.taskId = this.createTaskId(stockCode)
        task.id = this.createTaskId(stockCode)
        task.chatContent = task.createPrompt()

        if(TaskHandleFactory.TASK_QUEUE.asScala.filter(_.id.equals(task.id)).size == 0) {
          //todo 加入任务处理队列
          val queueSize = TaskHandleFactory.TASK_QUEUE.size()
          TaskHandleFactory.TASK_QUEUE.push(task)
        }
      }
      val times = timesMap.get(stockCode) + 1
      timesMap.put(stockCode, times)
    })


  }

  /***
   * 查询股票分析的结果
   *
   * @param stockCode
   * @return
   */
  def selectTaskResult(stockCode: String, force: Boolean = false): List[String] = synchronized {

    if(map.get(stockCode)!=null && map.get(stockCode).size > 0){
      map.get(stockCode)
    }
    else {

      val taskId = this.createTaskId(stockCode)
      val list = new ListBuffer[String]
      val files = new File(task_ai).listFiles()

      files.filter(_.isFile).foreach(f => {
        val lines = FileUtils.readLines(f, "UTF-8")
        if (lines.asScala.filter(_.contains(taskId)).size > 0) {
          list ++= lines.asScala
          map.put(stockCode, list.toList)
        }
      })
      if (list.size == 0 && force) {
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
