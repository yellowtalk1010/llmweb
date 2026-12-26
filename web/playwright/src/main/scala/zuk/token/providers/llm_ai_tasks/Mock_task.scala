package zuk.token.providers.llm_ai_tasks

/***
 * mock一个假的任务数据
 */
class Mock_task extends ITask {

  override def createPrompt(): String = {
    "hello world."
  }

}
