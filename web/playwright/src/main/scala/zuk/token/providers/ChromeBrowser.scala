package zuk.token.providers

import com.microsoft.playwright.{Browser, BrowserContext, Playwright, Route}
import zuk.token.providers.deepseek.DeepseekWeb

import java.net.http.HttpClient
import java.time.Duration
import java.util
import java.util.concurrent
import java.util.concurrent.Executors
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*

object ChromeBrowser {

  //val httpClient = HttpClient.newBuilder.connectTimeout(Duration.ofSeconds(15)).build

  private var playwright: Playwright = null

  private var browser: Browser = null

  private var browserContexts: util.List[BrowserContext] = null

  var browserContext: BrowserContext = null

  private val chatList = Array[IProviderToken]().toBuffer

  val executors = concurrent.Executors.newCachedThreadPool()

  /***
   *
   * 启动chrome的debug监听模式
   *
   * @param list
   */
  def init(list: List[IProviderToken]): Unit = {

    playwright = Playwright.create
    browser = playwright.chromium.connectOverCDP("http://127.0.0.1:9222")
    browserContexts = browser.contexts
    browserContext = if (browserContexts != null && browserContexts.size() > 0) {
      browserContexts.asScala.head
    }
    else {
      println("未监听chrome浏览器")
      null
    }

    chatList ++= list

    //启动监听程序
    println("启动监听")
    if (browserContext != null){
      this.onListenRequest()
      chatList.foreach(e=>{
        executors.execute(e)
      })
    }
  }


  private def onListenRequest(): Unit = {
    try {

      //println("输出全部URL地址")
      val urls = browserContext.pages().asScala.map(_.url()).toList
      //urls.foreach(println)

      //println("输出全部cookie")
      val cookies = browserContext.cookies(urls.asJava)
      cookies.asScala.foreach(c => {
        val k = c.name
        val v = c.value
        //println(s"${k}=${v}")
      })

      //todo 添加监听
      browserContext.onRequest(handle=>{
        val url = handle.url()
        chatList.foreach(c=>{
          c.onListenRequest(handle)
        })
      })
    }
    catch {
      case exception: Exception =>
    }
  }

}
