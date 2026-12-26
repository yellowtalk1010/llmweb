package zuk.token.test

import zuk.token.providers.llm_ai_tasks.ITask

class TaskTest extends ITask {

  override def createPrompt(): String = {
    this.chatContent
  }
}
