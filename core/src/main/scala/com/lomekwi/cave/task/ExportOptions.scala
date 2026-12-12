package com.lomekwi.cave.task

import com.badlogic.gdx.utils.Json
import com.badlogic.gdx.utils.JsonValue

/**
 * 导出参数数据模型。
 */
class ExportOptions extends Json.Serializable {
  var outputPath: Option[String] = None
  var width: Int = 0
  var height: Int = 0
  var fps: Double = 0
  var bitrate: Int = 0

  def this(outputPath: String, width: Int, height: Int, fps: Double, bitrate: Int) = {
    this()
    this.outputPath = Some(outputPath)
    this.width = width
    this.height = height
    this.fps = fps
    this.bitrate = bitrate
  }

  def setFrom(other: ExportOptions): Unit = {
    outputPath = other.outputPath
    width = other.width
    height = other.height
    fps = other.fps
    bitrate = other.bitrate
  }

  /** 以 Mbps 为单位读写 [[bitrate]]。 */
  def getBitrateMbps: Double = {
    bitrate / 1_000_000.0
  }

  def setBitrateMbps(mbps: Double): Unit = {
    this.bitrate = (mbps * 1_000_000).toInt
  }

  override def write(json: Json): Unit = {
    json.writeValue("outputPath", outputPath.getOrElse(""))
    json.writeValue("width", width)
    json.writeValue("height", height)
    json.writeValue("fps", fps)
    json.writeValue("bitrateMbps", getBitrateMbps)
  }

  override def read(json: Json, jsonData: JsonValue): Unit = {
    outputPath = Option(jsonData.getString("outputPath", "")).filter(_.nonEmpty)
    width = jsonData.getInt("width", 1920)
    height = jsonData.getInt("height", 1080)
    fps = jsonData.getDouble("fps", 30.0)
    setBitrateMbps(jsonData.getDouble("bitrateMbps", 6.0))
  }
}
