package zuk.sast.spring.controller.llm_ai_task

import jakarta.annotation.PostConstruct
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component
import zuk.sast.spring.controller.llm_ai_task.Task_EasymoneyConcept
import zuk.sast.spring.controller.mapper.StockMapper
import zuk.sast.spring.controller.mapper.entity.StockInfoEntity
import zuk.token.TaskHandleFactory
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.dto.TsStock
import zuk.tu_share.utils.{Dataset_all_stocks_csv_file, Dataset_concept_dir, Dataset_module_history_rtk_dir}

import java.io.File
import java.util.concurrent.Executors
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

/***
 * ai分析股票的概念和板块
 */
@Component
class Task_EasymoneyConcept_Compont {

  var executor = Executors.newSingleThreadExecutor()

  var stockInfoEntityList = new ListBuffer[StockInfoEntity]


  /***
   * 根据股票代码构建md5作为唯一id
   *
   * @param input
   * @return
   */
  private def md5(input: String): String = {
    try {
      import java.nio.charset.StandardCharsets
      import java.security.MessageDigest

      val md = MessageDigest.getInstance("MD5")
      val digest = md.digest(input.getBytes(StandardCharsets.UTF_8))
      val sb = new java.lang.StringBuilder
      for (b <- digest) {
        sb.append(String.format("%02x", b & 0xff))
      }
      sb.toString
    } catch {
      case e: Exception =>
        throw new RuntimeException("MD5计算失败", e)
    }
  }
  
  private def initTask(): Unit = synchronized {

    if (stockInfoEntityList.size > 5000) {
      return 
    }
    
    //todo 初始化股票的 概念和板块 信息
    stockInfoEntityList ++=
      Dataset_all_stocks_csv_file.getTsStockList.map(e=>(e.ts_code, e)).map(e => {
        val stockInfoEntity = new StockInfoEntity()
        stockInfoEntity.stockCode = e._2.ts_code
        stockInfoEntity.stockName = e._2.name
        stockInfoEntity.concept = Dataset_concept_dir.getConcept(e._2.ts_code)
        stockInfoEntity.id = md5(stockInfoEntity.stockCode)
        stockInfoEntity.conceptFile = Dataset_concept_dir.getFile(e._2.ts_code)
        stockInfoEntity
      })

    //todo 重复的股票直接退出，人工处理
    this.stockInfoEntityList.toList.groupBy(_.stockCode).filter(_._2.size > 1).map(_._2).foreach(ls => {
      println(s"股票重复:${ls.head.stockCode}, ${ls.head.stockName}")
      System.exit(1)
    })

    //todo 启动 AI 任务
    this.stockInfoEntityList.filter(e => StringUtils.isEmpty(e.concept)).foreach(e => {
      val tsStock = new TsStock(e.stockCode)

      val task = new Task_EasymoneyConcept
      task.id = e.id
      task.stockCode = e.stockCode
      task.stockName = e.stockName
      task.stockConceptURL = tsStock.conceptURL
      task.chatContent = task.createPrompt()

      //todo 添加任务
      TaskHandleFactory.TASK_QUEUE.push(task)
    })

    println(s"任务总数：${TaskHandleFactory.TASK_QUEUE.size()}")
  }

  @PostConstruct
  def init(): Unit = {

    //todo 判断AI任务引擎初始化启动成功
    if(!TaskHandleFactory.initTask()){
      return
    }

    initTask()
    
    executor.execute(()=>{
      //启动
      var st = true
      while (st){
        try {
          //任务结果保存文件夹
          val taskResultDir = new File("task_ai")
          if(taskResultDir.exists() && taskResultDir.isDirectory){
            //获取全部结果文件
            val files = taskResultDir.listFiles()
            val filecontextList = files.map(f=>{
              val lines = FileUtils.readLines(f, "UTF-8")
              val str = lines.asScala.mkString("\n")
              (f, str)
            })

            val delFiles = new ListBuffer[File]

            //任务与结果进行匹配
            this.stockInfoEntityList.filter(e => StringUtils.isEmpty(e.concept)).foreach(entity => {
              val id = entity.id
              //根据任务id判断
              filecontextList.filter(tp2=>tp2._2.contains(id)).foreach(tp2=>{
                entity.concept = tp2._2
                FileUtils.writeStringToFile(new File(entity.conceptFile), entity.concept, "UTF-8") //写入股票的板块和概念
                println(s"删除${entity.stockCode}, ${entity.stockName}, ${tp2._1.getAbsolutePath}")
                delFiles += tp2._1
                this.stockInfoEntityList.filter(_.id.equals(entity.id)).foreach(_.concept = entity.concept)
              })
            })
            //删除结果
            delFiles.foreach(f=>{
              println(s"删除结果文件:${f.getAbsolutePath}")
              f.delete()
            })
          }
          else {
            st = false
          }

          Thread.sleep(5 * 60 * 1000)
        }
        catch {
          case exception: Exception =>
            exception.printStackTrace()
        }
      }
    })
  }

}
