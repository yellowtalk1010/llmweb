package zuk.sast.spring.controller.llm_ai_task

trait ITaskService {

  val task_ai = "task_ai"

  def taskName: String

  /** *
   * 创建任务id
   *
   * @param input
   * @return
   */
  def createTaskId(input: String): String
//  def createTaskId(input: String): String = {
//    try {
//      import java.nio.charset.StandardCharsets
//      import java.security.MessageDigest
//
//      val md = MessageDigest.getInstance("MD5")
//      val digest = md.digest(input.getBytes(StandardCharsets.UTF_8))
//      val sb = new java.lang.StringBuilder
//      for (b <- digest) {
//        sb.append(String.format("%02x", b & 0xff))
//      }
//      input + "_" + sb.toString
//    } catch {
//      case e: Exception =>
//        throw new RuntimeException("MD5计算失败", e)
//    }
//  }


  /***
   * 任务结果处理
   *
   * @return
   */
  def handleTaskResult(): Unit

}
