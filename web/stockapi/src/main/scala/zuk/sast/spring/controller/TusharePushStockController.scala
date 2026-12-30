package zuk.sast.spring.controller

import com.alibaba.fastjson2.{JSONArray, JSONObject}
import jakarta.annotation.PostConstruct
import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.{GetMapping, RequestMapping, RestController}
import zuk.sast.spring.controller.component.TushareInitMA4ModelMA5ModelComponent
import zuk.sast.spring.controller.service.tushareStockImpl.{QuerTushareStockDto, TushareStock_limit_down_Impl, TushareStock_limit_up_Impl, TushareStock_module_Impl}
import zuk.similar.SimilartyUtil
import zuk.tu_share.ParseCammandParam
import zuk.tu_share.dto.TsStock
import zuk.tu_share.module.IModel
import zuk.tu_share.pass.PassFactory
import zuk.tu_share.utils.*

import java.io.File
import java.math.{BigDecimal, RoundingMode}
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util
import java.util.Date
import java.util.concurrent.Executors
import scala.beans.BeanProperty
import scala.collection.mutable.ListBuffer
import scala.jdk.CollectionConverters.*


case class FenciResDto(@BeanProperty modCls: String,
                       @BeanProperty tsCode: String,
                       @BeanProperty tsName: String,
                       @BeanProperty fenciList: List[(String, Int)]
                      )

/***
 * 股票推荐列表
 */
@RestController
@RequestMapping(value = Array("push_stocks"))
@Component
class TusharePushStockController {

  private val log = LoggerFactory.getLogger(classOf[TusharePushStockController])

  private val Executor_Service = Executors.newCachedThreadPool()

  @Autowired
  private var tushareInitMA4ModelMA5ModelComponent: TushareInitMA4ModelMA5ModelComponent = _

  //获取跌停
  @Autowired
  private var tushareStock_limit_down_Impl: TushareStock_limit_down_Impl = null

  //获取涨停
  @Autowired
  private var tushareStock_limit_up_Impl: TushareStock_limit_up_Impl = null

  @Autowired
  var tushareStockAnalysisForAIController: TushareStockAnalysisForAIController = null

  @PostConstruct
  def init(): Unit = {
    val stockResultJsonPath = ParseCammandParam.param.engineInfo.result_json_dir
    log.info(s"tushare推荐结果存储路径：${stockResultJsonPath}")
    if(!new File(stockResultJsonPath).exists()){
      log.error(s"tushare推荐结果存储路径：${stockResultJsonPath}。错误")
      System.exit(1)
    }
  }

  /***
   * 获取结果文件路径
   * @return
   */
  private def getStockResultJsonPath(tradeDate: String = ""): File = {


    if(StringUtils.isNotBlank(tradeDate)){
      val file = new File(s"${ParseCammandParam.param.engineInfo.result_json_dir}${File.separator}${tradeDate}")
      file
    }
    else {
      val sdf = new SimpleDateFormat("yyyyMMdd")
      val file = new File(s"${ParseCammandParam.param.engineInfo.result_json_dir}${File.separator}${sdf.format(new Date())}")
      file
    }

  }


  /***
   * 根据模型的胜率排序
   * @return
   */
  private def getModuleSortList: List[IModel] = {
    try {
      val properties = Dataset_module_history_rtk_dir.getProperties()
      PassFactory.engineModuleList().sortBy(_.winRate).reverse
    }
    catch {
      case exception: Exception =>
        exception.printStackTrace()
        List.empty
    }
  }


  /***
   * 获取模型列表
   * @return
   */
  @GetMapping(value = Array("moduleList"))
  def moduleList(): util.Map[String, Object] = {
    
    val sortedModels = getModuleSortList
    val list = sortedModels.map(e=>{

      val map = util.HashMap[String, String]()
      val cls = e.getClass.getSimpleName

      val name = e.desc()
      map.put("cls", cls)
      map.put("name", s"${cls}：${e.winRate} ${e.desc()}") //输出模型名称，胜率，模型描述
      map
    }).toBuffer

    val allMap = new util.HashMap[String, String]()
    allMap.put("cls", "ALL_MODEL")
    allMap.put("name", "全部模型")

    list.prepend(allMap)

    log.info(s"模型类型列表：${list.map(JSONObject.toJSONString(_)).mkString("; ")}")
    val map = new util.HashMap[String, Object]()
    map.put("code", "success")
    map.put("data", list.asJava)
    map
  }

  /** *
   * 获取关注股票
   *
   * @return
   */
  def getAllAttention(): Set[String] = {
    TushareInitMA4ModelMA5ModelComponent.getStockEntityList.filter(_.stockType.equals(TushareInitMA4ModelMA5ModelComponent.attention_str)).map(_.stockCode).toSet
  }

  /** *
   * 获取购买股票
   *
   * @return
   */
  def getAllBuy(): Set[String] = {
    TushareInitMA4ModelMA5ModelComponent.getStockEntityList.filter(_.stockType.equals(TushareInitMA4ModelMA5ModelComponent.buy_str)).map(_.stockCode).toSet
  }

  /***
   * 输出模型推荐的结果
   * 
   * @param tradedate 交易日期
   * @param modType 选择的模型名称
   * @return
   */
  @GetMapping(value = Array("list"))
  def list(tradedate: String, modType: String, group: Boolean): util.Map[String, Object] = {


    val response = new util.HashMap[String, Object]()
    response.put("code", s"success")
    response.put("time", s"${System.currentTimeMillis()}")

    val trade_date = if(StringUtils.isNotBlank(tradedate))
      response.put("tradedate", tradedate)
      val selectDate = tradedate.replaceAll("-", "")
      log.info(s"选择模型:${modType}， 用户选择交易日期：${selectDate}")
      selectDate
    else {
      val result_json_dir = new File(ParseCammandParam.param.engineInfo.result_json_dir)
      if(!result_json_dir.exists()){
        println(s"${result_json_dir.getAbsolutePath}路径不存在")
        System.exit(1)
      }
      // 取当日时间
      val sdf = new SimpleDateFormat("yyyy-MM-dd")
      val str = sdf.format(new Date()).replaceAll("-", "")
      response.put("tradedate", str)
      str
    }
    println(s"推荐结果的交易日期:${trade_date}")

    //判断结果路径是否存在
    val file: File = new File(s"${ParseCammandParam.param.engineInfo.result_json_dir}${File.separator}${trade_date}")
    log.info(s"推荐结构路径:${file.getAbsolutePath}, ${file.exists()}")
    if(!file.exists()){
      response.put("data", Array(new util.HashMap[String, Object]()).toList.asJava)
      log.info(s"分析引擎结果路径不存在: ${file.getAbsolutePath}")
      return response
    }

    //TODO 列出今天模型推荐的全部结果文件集
    val todayModelAdviseJsonFiles = file.listFiles().filter(f=>f.getName.endsWith(".json") && f.getName.startsWith(trade_date)).sortBy(_.getName).reverse
    log.info(s"输出今日模型推荐的最新结果json文件：${todayModelAdviseJsonFiles.map(_.getName).head}")
    val subJsonFiles = if(todayModelAdviseJsonFiles.size > 5){
      todayModelAdviseJsonFiles.take(5)
    } else {
      todayModelAdviseJsonFiles
    }

    //TODO 从推荐结果文件中读取结果对象
    val stockResultJsonList = subJsonFiles.map(file=>{
      val fileJsonResultArray = JSONArray.parseArray(FileUtils.readFileToString(file, Charset.forName("UTF-8")), classOf[StockResultJson])
      fileJsonResultArray.asScala.map(e=>{
        e.similarity = e.similartyDesc //写入引擎计算的相似度数据
        val stockModleType = e.modClsName

        val tsStock = new TsStock(e.ts_code)
        e.eastmoneyURL = tsStock.eastmoneyURL
        e.conceptURL = tsStock.conceptURL
        e.zjlxURL = tsStock.zjlxURL

        e.file = file
        e.fileName = file.getName
        val optionTp3 = IncreateDecreateRateDescUtil.getDescription(e.ts_code)

        val concept = Dataset_concept_dir.getConcept(e.ts_code)
        e.concept = concept
        e.remark = optionTp3.get._4 + concept
        e.tradeDate = trade_date
        e
      }).sortBy(_.modWinRate).reverse
    })

    //根据模型胜率排序，key是模型，value模型胜率
    val modSet = modType.split(";").toSet //切割用户选择的模型
    val modWinRateClsNames = stockResultJsonList.flatMap(e=>e)
      .groupBy(_.modClsName)
      .filter(e=>modSet.map(_.toUpperCase).contains(e._1.toUpperCase))
      .map(e=>(e._1, e._2.toList.head)).toList
      .sortBy(_._2.modWinRate).reverse //根据胜率排序，由高至低
      .map(e=>(e._1, e._2.modWinRate))

    log.info(s"模型胜率从高至低排序：${modWinRateClsNames.map(e=>{s"${e._1},${e._2}"}).mkString("; ")}")

    //获取最新的推荐数据
    val heads = stockResultJsonList.head
    //获取历史的推荐数据
    val histories = stockResultJsonList.slice(1, stockResultJsonList.length).flatMap(e=>e).sortBy(_.modWinRate).reverse

    //TODO 根据模型分类：（模型，模型最新推荐，模型历史推荐）
    val pushStocks = modWinRateClsNames.map(_._1).map(clsName=>{
      //最新数据
      val headList = heads.filter(_.modClsName.equals(clsName)).sortBy(_.turnoverRate).reverse
      //历史数据
      val historyList = histories.filter(_.modClsName.equals(clsName)).groupBy(_.ts_code).map(e=>{
        if(e._2.size==1){
          e._2.head
        }
        else {
          e._2.sortBy(_.file.getName).head //取最早推荐
        }
      }).toList
        .filter(e=> !headList.map(_.ts_code).contains(e.ts_code)) //不能在headList中
        .sortBy(_.turnoverRate)
        .reverse

      (clsName, headList, historyList)

    }).map(tp3=>(
        tp3._1,
        tp3._2.toList.filter(! _.name.contains("ST")).filter(_.turnoverRate.toFloat > 0.6), //活跃度
        tp3._3.filter(! _.name.contains("ST")).filter(_.turnoverRate.toFloat > 0.6) //活跃度
    ) //移除ST股票
    ).filter(tp3=>(tp3._2 ++ tp3._3).size > 0)

    //TODO 添加基本信息
    this.handleBaseInfo(trade_date = trade_date, pushStocks = pushStocks)

    if(group){
      //TODO 计算推荐数据的相似度
      pushStocks.foreach(tp3=>{
        //仅对推荐的最新股票做相似度计算
        tp3._2.zipWithIndex.foreach(tp2 => {
          tp2._1.similarity = SimilartyUtil.getTsCode(tp2._1.ts_code, trade_date).desc //相似度计算
          println(s"${tp2._1.modClsName}=================相似度计算完成: ${tp2._2 + 1}/ ${tp3._2.size}")
        })
      })
    }

    //TODO 处理AI分析结果
    handleAI(pushStocks)

    //TODO 处理分词信息
    val fenciTp2 = this.handleFenci(trade_date = trade_date, pushStocks = pushStocks)
    val hotFenCiList = fenciTp2._1
    val coolFenCiList = fenciTp2._2

    //处理整个模型推荐的股票分词信息
    val maplist = pushStocks.map(tp3=>{

      //对推荐股票的板块和概念进行分词
      val fenciTp2 = FenCi_Util.createFenCi(tp3._2.map(_.concept).toList)
      val fenci = fenciTp2._2

      val head = (tp3._2 ++ tp3._3).head
      val map = new util.HashMap[String, Object]()
      map.put("time", s"${head.file.getName}---【${new SimpleDateFormat("HH:mm:ss").format(new Date())}】---${fenci}")
      map.put("module", s"【${head.modWinRate}】${head.modDesc}【${head.modClsName}】")
      map.put("heads", tp3._2.asJava)
      map.put("histories", tp3._3.asJava)
      map

    }).asJava


    if(maplist.size() == 0){
      val emptyMap = new util.HashMap[String, Object]()
      emptyMap.put("time", "无")
      response.put("data", Array(emptyMap).toList.asJava)
    }
    else {

      val str1 = hotFenCiList.map(e=>s"${e._1}/${e._2}").mkString("; ")
      val str2 = coolFenCiList.map(e=>s"${e._1}/${e._2}").mkString("; ")
      
      response.put("data", maplist)
      response.put("hotStock", Array(s"热点（${hotFenCiList.size}）:${str1}", s"冰点（${coolFenCiList.size}）:${str2}").toList.asJava)
    }

    response

  }

  private def handleAI(pushStocks: List[Tuple3[String, List[StockResultJson], List[StockResultJson]]]): Unit = {
    pushStocks.flatMap(_._2).foreach(dto=>{
      dto.analysisForAI = this.tushareStockAnalysisForAIController.getResult(dto.ts_code)
    })
  }


  /***
   * 处理分词信息
   *
   * @param pushStocks 推荐的股票
   */
  private def handleFenci(trade_date: String,
                          pushStocks: List[Tuple3[String, List[StockResultJson], List[StockResultJson]]]): Tuple2[List[(String, Int)],  List[(String, Int)]] = {


    //TODO 从涨停和跌停中获取涨停的板块
    val hotDtos = this.tushareStock_limit_up_Impl.getStocks(QuerTushareStockDto("", TushareStock_limit_up_Impl.limit_up, trade_date, trade_date)).asScala
    if(hotDtos!=null && hotDtos.size>0){
      log.info(s"涨停的日期：${hotDtos.groupBy(_.tradedate).map(_._1).mkString(";")}")
    }
    val hotConcepts = hotDtos.map(_.concept).toList
    val hotFenCiList = FenCi_Util.createFenCi(hotConcepts)._1.take(50) //获取前50个热点词

    val coolDtos = this.tushareStock_limit_down_Impl.getStocks(QuerTushareStockDto("", TushareStock_limit_down_Impl.limit_down, trade_date, trade_date)).asScala
    if (coolDtos != null && coolDtos.size > 0) {
      log.info(s"跌停的日期：${coolDtos.groupBy(_.tradedate).map(_._1).mkString(";")}")
    }
    val coolConcepts = coolDtos.map(_.concept).toList
    val coolFenCiList = FenCi_Util.createFenCi(coolConcepts)._1.take(50) //获取前50个冰点词

    //TODO 按模型推荐处理热点问题
    val hotFenciResDtoList = ListBuffer[FenciResDto]()
    val coolFenciResDtoList = ListBuffer[FenciResDto]()
    pushStocks.foreach(tp3 => {

      (tp3._2 ++ tp3._3).foreach(stockResultJson => {
        //todo 对推荐的股票所在板块和概念进行分词
        val fenciSet = FenCi_Util.createFenCi(List(stockResultJson.concept))._1.map(_._1).toSet

        //todo 匹配冰点板块
        val coolFenciResDto = FenciResDto(
          stockResultJson.modClsName,
          stockResultJson.ts_code,
          stockResultJson.name,
          fenciSet.flatMap(w => {
            coolFenCiList.filter(hw => hw._1.equals(w))
          }).toList.sortBy(_._2).reverse
        )

        val sum1 = coolFenciResDto.fenciList.map(e => {
          val rate = new BigDecimal(e._2).divide(new BigDecimal(coolConcepts.size), 3, RoundingMode.UP).floatValue()
          rate.floatValue()
        }).sum
        stockResultJson.coolSectors = coolFenciResDto.fenciList.map(e => {
          s"${e._1}【${e._2}/${coolConcepts.size}】"
        }).mkString("; ") + s"${sum1}"


        //todo 记录最新推荐的股票的分析结果
        if (tp3._2.map(_.ts_code).contains(stockResultJson.ts_code)) {
          //判断是否在最新推荐的股票序列里面，如果是，则保存起来
          coolFenciResDtoList += coolFenciResDto
        }

        //todo 分词后去匹配热点板块
        val hotFenciResDto = FenciResDto(
          stockResultJson.modClsName,
          stockResultJson.ts_code,
          Dataset_all_stocks_csv_file.getTsStock(stockResultJson.ts_code).name,
          fenciSet.flatMap(w => {
            hotFenCiList.filter(hw => hw._1.equals(w))
          }).toList.sortBy(_._2).reverse
        )

        val sum2 = hotFenciResDto.fenciList.map(e => {
          val rate = new BigDecimal(e._2).divide(new BigDecimal(hotConcepts.size), 3, RoundingMode.UP).floatValue()
          rate.floatValue()
        }).sum
        stockResultJson.hotSectors = hotFenciResDto.fenciList.map(e => {
          s"${e._1}【${e._2}/${hotConcepts.size}】"
        }).mkString("; ") + s"${sum2}"


        //todo 记录最新推荐的股票的分析结果
        if (tp3._2.map(_.ts_code).contains(stockResultJson.ts_code)) {
          //判断是否在最新推荐的股票序列里面，如果是，则保存起来
          hotFenciResDtoList += hotFenciResDto
        }

      })

    })



    pushStocks.foreach(tp3=>{
      val modName = tp3._1

      val LEN = 8
      val hotFenciTypeList = hotFenciResDtoList.filter(_.modCls.equals(modName)).sortBy(_.fenciList.size).reverse //股票的板块和概念，分词后，出现在热点题材（涨停）中分词的类型
      val hotFenciNumList = hotFenciResDtoList.filter(_.modCls.equals(modName)).sortBy(_.fenciList.map(_._2).sum).reverse //分词类型的数量

      val hotStr1 = (if (hotFenciTypeList.size > LEN) {
        hotFenciTypeList.take(LEN)
      }
      else {
        hotFenciTypeList
      }).map(e => s"【${e.modCls}, ${e.tsCode}, ${e.tsName}】").mkString("; ")

      val hotStr2 = (if (hotFenciNumList.size > LEN) {
        hotFenciNumList.take(LEN)
      }
      else {
        hotFenciNumList
      }).map(e => s"【${e.modCls}, ${e.tsCode}, ${e.tsName}】").mkString("; ")

      tp3._2.filter(e=>hotStr1.contains(e.ts_code)).foreach(e=>{
        e.descList.add(s"命中热点类型")
      })

      tp3._2.filter(e => hotStr2.contains(e.ts_code)).foreach(e => {
        e.descList.add(s"命中热点数量")
      })

      val coolFenciTypeList = coolFenciResDtoList.filter(_.modCls.equals(modName)).sortBy(_.fenciList.size).reverse //股票的板块和概念，分词后，出现在热点题材（涨停）中分词的类型
      val coolFenciNumList = coolFenciResDtoList.filter(_.modCls.equals(modName)).sortBy(_.fenciList.map(_._2).sum).reverse //分词类型的数量

      val coolStr1 = (if (coolFenciTypeList.size > LEN) {
        coolFenciTypeList.take(LEN)
      }
      else {
        coolFenciTypeList
      }).map(e => s"【${e.modCls}, ${e.tsCode}, ${e.tsName}】").mkString("; ")

      val coolStr2 = (if (coolFenciNumList.size > LEN) {
        coolFenciNumList.take(LEN)
      }
      else {
        coolFenciNumList
      }).map(e => s"【${e.modCls}, ${e.tsCode}, ${e.tsName}】").mkString("; ")

      tp3._2.filter(e => coolStr1.contains(e.ts_code)).foreach(e => {
        e.descList.add(s"命中冰点类型")
      })

      tp3._2.filter(e => coolStr2.contains(e.ts_code)).foreach(e => {
        e.descList.add(s"命中冰点数量")
      })

    })

    (hotFenCiList, coolFenCiList)

  }

  /***
   * 处理基本信息
   *
   * @param trade_date 交易日期
   * @param pushStocks 推荐的股票
   */
  private def handleBaseInfo(trade_date: String,
                             pushStocks: List[Tuple3[String, List[StockResultJson], List[StockResultJson]]]): Unit = {

    //TODO 计算历史上出现的次数
    //计算前推30天的具体日期
    val historyDay = LocalDate.now().minusDays(30)
    val formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
    val historyStr = historyDay.format(formatter)

    val allAttentionCodes = getAllAttention() //全部关注的股票
    val allBuyCodes = getAllBuy() //全部购买的股票

    pushStocks.flatMap(e=>e._2 ++ e._3).foreach(stockResultJson=>{

      //todo 添加股票所在板块信息
      val tsStock = new TsStock(stockResultJson.ts_code)
      val boardName = tsStock.getBoardName(stockResultJson.ts_code)
      stockResultJson.name = s"${stockResultJson.name}【${boardName}】" //添加股票所在板块，深圳主板，上海主板，创业，科创，北交等。

      //todo 关联高风险的退市风险
      val dangersDesc = Dataset_dangers_stock_dir.getDangersDesc(stockResultJson.ts_code)
      if(StringUtils.isNotBlank(dangersDesc)){
        stockResultJson.name = s"${stockResultJson.name}【${dangersDesc}】"
      }

      //todo 在历史结论中出现的次数
      TushareStock_module_Impl.modelTestbackResultMap.asScala.map(tp2 => {
        val ls = tp2._2.filter(_.stockCode.equals(stockResultJson.ts_code)).filter(_.tradedate.toLong > historyStr.toLong)
        val times = ls.size
        if(times==0){
          ""
        }
        else {
          s"${tp2._1}(${times}次，最近${ls.head.tradedate})"
        }
      }).filter(StringUtils.isNotBlank(_)).map(_.replaceAll("_MODEL", "")).foreach(stockResultJson.descList.add(_))

      //todo 计算龙虎榜信息
      stockResultJson.topInstitutions = Dataset_top_Inst_dir.existTopInst(stockResultJson.ts_code, trade_date)

      //
      if (allAttentionCodes.contains(stockResultJson.ts_code)) {
        stockResultJson.attention = "已关注"
      }
      if (allBuyCodes.contains(stockResultJson.ts_code)) {
        stockResultJson.buy = "已购买"
      }
    })
  }


}
