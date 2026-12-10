package com.stupidbeauty.shutdownat2100.helper;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import com.stupidbeauty.shutdownat2100.Sda2Message;
import com.stupidbeauty.shutdownat2100.ShutDownAt2100ConfigurationMessage;
import com.upokecenter.cbor.CBORObject;

import org.apache.commons.io.FileUtils;

import java.io.File;

/**
 * 21点关机配置文件的读取器。
 *
 * <p><b>配置文件是关机时间的唯一真源。</b>由 21点关机应用
 * （{@code com.stupidbeauty.shutdownat2100androidnative}）写入外置存储，
 * 本类为辅助库内各配套应用（灵桌面、动态壁纸、未来姐姐、太极记账等）
 * 提供统一的读取入口。</p>
 *
 * <p>读取路径：{@code /sdcard/etc/ShutDownAt2100/shutdownat2100.oot}（CBOR 格式）。</p>
 *
 * <p>读取失败（无权限、文件不存在、格式损坏）时一律返回 {@code null}，
 * 由调用方回退到本地备份或合理默认值，绝不抛异常。</p>
 *
 * @author root 蔡火胜。
 */
public class ShutDownAt2100ConfigurationReader
{
    /**
     * 输出调试信息时使用的标记。
     */
    private static final String TAG="ShutDownAt2100ConfigReader"; //!< Debug tag.

    /**
     * 配置文件名。
     */
    private static final String CONFIGURATION_FILE_NAME="shutdownat2100.oot"; //!< 配置文件名。

    /**
     * 读取到的配置内容。
     */
    public static class Configuration
    {
        /**
         * 关机小时数。-1 表示未配置。
         */
        public int shutDownHour=-1;

        /**
         * 关机分钟数。-1 表示未配置。
         */
        public int shutDownMinute=-1;

        /**
         * 早晨阈值小时数。-1 表示未配置。
         */
        public int morningHour=-1;

        /**
         * 早晨阈值分钟数。-1 表示未配置。
         */
        public int morningMinute=-1;

        /**
         * 关机时间是否有效。
         *
         * @return 小时数与分钟数都在合法范围内返回true。
         */
        public boolean hasValidShutDownTime()
        {
            return (shutDownHour>=0 && shutDownHour<=23 && shutDownMinute>=0 && shutDownMinute<=59);
        }
    } //public static class Configuration

    /**
     * 不允许实例化。
     */
    private ShutDownAt2100ConfigurationReader()
    {
        //工具类，禁止实例化。
    }

    /**
     * 读取外置存储中的关机时间配置文件。
     *
     * @param context 上下文。
     * @return 读取到的配置。读取失败时返回null。
     */
    public static Configuration read(Context context)
    {
        if (null==context)
        {
            return null;
        } //if (null==context)

        //Android 11及以上需要 MANAGE_EXTERNAL_STORAGE 才能访问外置存储任意路径。
        if (Build.VERSION.SDK_INT>=Build.VERSION_CODES.R && !ExternalStoragePermissionChecker.hasManageExternalStoragePermission(context))
        {
            Log.w(TAG, "read, no MANAGE_EXTERNAL_STORAGE permission, return null."); //Debug.
            return null;
        } //if (Build.VERSION.SDK_INT>=Build.VERSION_CODES.R && ...)

        File configurationFile=getConfigurationFile();

        if (null==configurationFile || !configurationFile.exists())
        {
            Log.d(TAG, "read, configuration file not exists, return null."); //Debug.
            return null;
        } //if (null==configurationFile || !configurationFile.exists())

        try
        {
            byte[] messageContent= FileUtils.readFileToByteArray(configurationFile); //读取内容。

            Sda2Message amqpMessage= Sda2Message.parseFrom(messageContent); //解析消息。

            if (null==amqpMessage)
            {
                Log.w(TAG, "read, parsed message is null, return null."); //Debug.
                return null;
            } //if (null==amqpMessage)

            ShutDownAt2100ConfigurationMessage configurationMessage=amqpMessage.getShutDownAt2100ConfigurationMessage(); //获取配置消息。

            if (null==configurationMessage)
            {
                Log.w(TAG, "read, configuration message is null, return null."); //Debug.
                return null;
            } //if (null==configurationMessage)

            Configuration result=new Configuration(); //结果。
            result.shutDownHour=configurationMessage.getHour(); //获取关机小时数。
            result.shutDownMinute=configurationMessage.getMinute(); //获取关机分钟数。

            //早晨阈值：21点关机应用当前版本尚未写入该字段，保持 -1 表示未配置，由上层回退默认值。
            result.morningHour=-1;
            result.morningMinute=-1;

            Log.d(TAG, "read, shut down hour: " + result.shutDownHour + ", minute: " + result.shutDownMinute); //Debug.

            return result;
        } //try
        catch (Exception e)
        {
            Log.w(TAG, "read, failed: " + e.getMessage()); //Debug.
            return null;
        } //catch (Exception e)
    } //public static Configuration read(Context context)

    /**
     * 获取配置文件对象。
     *
     * @return 配置文件对象。
     */
    private static File getConfigurationFile()
    {
        File directory=new File(Constants.DirPath.FARMING_BOOK_APP_SD_CARD_PATH); //目录。

        if (!directory.exists())
        {
            directory.mkdirs(); //创建目录。
        } //if (!directory.exists())

        return new File(directory, CONFIGURATION_FILE_NAME); //配置文件。
    } //private static File getConfigurationFile()

} //public class ShutDownAt2100ConfigurationReader
