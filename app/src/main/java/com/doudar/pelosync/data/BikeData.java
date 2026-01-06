package com.doudar.pelosync.data;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * Parcelable class for reading bike sensor data from AffernetService.
 * Based on Grupetto implementation.
 */
public class BikeData implements Parcelable {
    public static final Creator<BikeData> CREATOR = new Creator<BikeData>() {
        @Override
        public BikeData createFromParcel(Parcel parcel) {
            return new BikeData(parcel);
        }

        @Override
        public BikeData[] newArray(int i) {
            return new BikeData[i];
        }
    };

    // Core metrics
    private long mRPM;
    private long mPower;
    private long mStepperMotorPosition;
    private long mLoadCellReading;
    private int mCurrentResistance;
    private int mTargetResistance;

    // Device info
    private String mFWVersionNumber;
    private byte[] mPacketData;
    private String mPacketTime;

    // Calibration
    private int mStepperMotorStartPosition;
    private int mStepperMotorEndPosition;
    private int mCalibrationState;
    private int mEncoderAngle;
    private int mSystemState;

    // Errors
    private int mErrorIndex;
    private int mError1Code;
    private String mError1Time;
    private int mError2Code;
    private String mError2Time;
    private int mError3Code;
    private String mError3Time;
    private int mError4Code;
    private String mError4Time;
    private int mError5Code;
    private String mError5Time;
    private int[] mErrorMap;

    // Load cell
    private String mLoadCellTable;
    private int mLoadCellTableCrc;
    private String mPSerial;
    private String mQSerial;
    private String mBikeFrameSerial;
    private String mLoadCellSerial;
    private float mLoadCellOffset;
    private int mDataWriteCycle;
    private String mDataWriteDate;
    private String mDataWriteTime;
    private int mLoadCellZeroData;
    private int mLoadCellCalSpan;
    private int mLoadCellTempCount;
    private float mResistanceOffset;
    private int mPositionOffset;
    private int mLoadCellTableStatus;
    private float mV1Resistance;
    private String mLoadCellVersion;
    private int mAppliedPositionOffset;
    private int mStallThreshold;
    private String mHardwareVersion;
    private int mADValue;

    // Power Zone Auto Follow
    private int mPowerZoneAutoFollowEnabled;
    private int mPowerZoneAutoFollowPowerSetPoint;
    private float mPowerZoneAutoFollowTargetResistance;
    private int mPowerZoneAutoFollowStatus;
    private int mPZAFRampUpRate;
    private int mPZAFRampDownRate;
    private int mPZAFMaxResistanceSetPoint;
    private int mPZAFMinUpdateRPM;

    private BikeData(Parcel parcel) {
        readFromParcel(parcel);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeLong(this.mRPM);
        parcel.writeLong(this.mPower);
        parcel.writeLong(this.mStepperMotorPosition);
        parcel.writeLong(this.mLoadCellReading);
        parcel.writeInt(this.mCurrentResistance);
        parcel.writeInt(this.mTargetResistance);
        parcel.writeString(this.mFWVersionNumber);
        parcel.writeByteArray(this.mPacketData);
        parcel.writeString(this.mPacketTime);
        parcel.writeInt(this.mStepperMotorStartPosition);
        parcel.writeInt(this.mStepperMotorEndPosition);
        parcel.writeInt(this.mCalibrationState);
        parcel.writeInt(this.mEncoderAngle);
        parcel.writeInt(this.mSystemState);
        parcel.writeInt(this.mErrorIndex);
        parcel.writeInt(this.mError1Code);
        parcel.writeString(this.mError1Time);
        parcel.writeInt(this.mError2Code);
        parcel.writeString(this.mError2Time);
        parcel.writeInt(this.mError3Code);
        parcel.writeString(this.mError3Time);
        parcel.writeInt(this.mError4Code);
        parcel.writeString(this.mError4Time);
        parcel.writeInt(this.mError5Code);
        parcel.writeString(this.mError5Time);
        parcel.writeIntArray(this.mErrorMap);
        parcel.writeString(this.mLoadCellTable);
        parcel.writeInt(this.mLoadCellTableCrc);
        parcel.writeString(this.mPSerial);
        parcel.writeString(this.mQSerial);
        parcel.writeString(this.mBikeFrameSerial);
        parcel.writeString(this.mLoadCellSerial);
        parcel.writeFloat(this.mLoadCellOffset);
        parcel.writeInt(this.mDataWriteCycle);
        parcel.writeString(this.mDataWriteDate);
        parcel.writeString(this.mDataWriteTime);
        parcel.writeInt(this.mLoadCellZeroData);
        parcel.writeInt(this.mLoadCellCalSpan);
        parcel.writeInt(this.mLoadCellTempCount);
        parcel.writeFloat(this.mResistanceOffset);
        parcel.writeInt(this.mPositionOffset);
        parcel.writeInt(this.mLoadCellTableStatus);
        parcel.writeFloat(this.mV1Resistance);
        parcel.writeString(this.mLoadCellVersion);
        parcel.writeInt(this.mAppliedPositionOffset);
        parcel.writeInt(this.mStallThreshold);
        parcel.writeString(this.mHardwareVersion);
        parcel.writeInt(this.mADValue);
        parcel.writeInt(this.mPowerZoneAutoFollowEnabled);
        parcel.writeInt(this.mPowerZoneAutoFollowPowerSetPoint);
        parcel.writeFloat(this.mPowerZoneAutoFollowTargetResistance);
        parcel.writeInt(this.mPowerZoneAutoFollowStatus);
        parcel.writeInt(this.mPZAFRampUpRate);
        parcel.writeInt(this.mPZAFRampDownRate);
        parcel.writeInt(this.mPZAFMaxResistanceSetPoint);
        parcel.writeInt(this.mPZAFMinUpdateRPM);
    }

    private void readFromParcel(Parcel parcel) {
        this.mRPM = parcel.readLong();
        this.mPower = parcel.readLong();
        this.mStepperMotorPosition = parcel.readLong();
        this.mLoadCellReading = parcel.readLong();
        this.mCurrentResistance = parcel.readInt();
        this.mTargetResistance = parcel.readInt();
        this.mFWVersionNumber = parcel.readString();
        this.mPacketData = parcel.createByteArray();
        this.mPacketTime = parcel.readString();
        this.mStepperMotorStartPosition = parcel.readInt();
        this.mStepperMotorEndPosition = parcel.readInt();
        this.mCalibrationState = parcel.readInt();
        this.mEncoderAngle = parcel.readInt();
        this.mSystemState = parcel.readInt();
        this.mErrorIndex = parcel.readInt();
        this.mError1Code = parcel.readInt();
        this.mError1Time = parcel.readString();
        this.mError2Code = parcel.readInt();
        this.mError2Time = parcel.readString();
        this.mError3Code = parcel.readInt();
        this.mError3Time = parcel.readString();
        this.mError4Code = parcel.readInt();
        this.mError4Time = parcel.readString();
        this.mError5Code = parcel.readInt();
        this.mError5Time = parcel.readString();
        int[] iArr = new int[15];
        this.mErrorMap = iArr;
        parcel.readIntArray(iArr);
        this.mLoadCellTable = parcel.readString();
        this.mLoadCellTableCrc = parcel.readInt();
        this.mPSerial = parcel.readString();
        this.mQSerial = parcel.readString();
        this.mBikeFrameSerial = parcel.readString();
        this.mLoadCellSerial = parcel.readString();
        this.mLoadCellOffset = parcel.readFloat();
        this.mDataWriteCycle = parcel.readInt();
        this.mDataWriteDate = parcel.readString();
        this.mDataWriteTime = parcel.readString();
        this.mLoadCellZeroData = parcel.readInt();
        this.mLoadCellCalSpan = parcel.readInt();
        this.mLoadCellTempCount = parcel.readInt();
        this.mResistanceOffset = parcel.readFloat();
        this.mPositionOffset = parcel.readInt();
        this.mLoadCellTableStatus = parcel.readInt();
        this.mV1Resistance = parcel.readFloat();
        this.mLoadCellVersion = parcel.readString();
        this.mAppliedPositionOffset = parcel.readInt();
        this.mStallThreshold = parcel.readInt();
        this.mHardwareVersion = parcel.readString();
        this.mADValue = parcel.readInt();
        this.mPowerZoneAutoFollowEnabled = parcel.readInt();
        this.mPowerZoneAutoFollowPowerSetPoint = parcel.readInt();
        this.mPowerZoneAutoFollowTargetResistance = parcel.readFloat();
        this.mPowerZoneAutoFollowStatus = parcel.readInt();
        this.mPZAFRampUpRate = parcel.readInt();
        this.mPZAFRampDownRate = parcel.readInt();
        this.mPZAFMaxResistanceSetPoint = parcel.readInt();
        this.mPZAFMinUpdateRPM = parcel.readInt();
    }

    // Core metric getters
    public long getRPM() { return mRPM; }
    public long getPower() { return mPower; }
    public int getCurrentResistance() { return mCurrentResistance; }
    public int getTargetResistance() { return mTargetResistance; }
    public long getStepperMotorPosition() { return mStepperMotorPosition; }
    public long getLoadCellReading() { return mLoadCellReading; }

    // Device info getters
    public String getFWVersionNumber() { return mFWVersionNumber; }
    public String getBikeFrameSerial() { return mBikeFrameSerial; }
    public String getPSerial() { return mPSerial; }
    public String getQSerial() { return mQSerial; }
    public String getLoadCellSerial() { return mLoadCellSerial; }
    public String getHardwareVersion() { return mHardwareVersion; }

    // Calibration getters
    public int getCalibrationState() { return mCalibrationState; }
    public int getSystemState() { return mSystemState; }

    // Error getters
    public int getErrorIndex() { return mErrorIndex; }
    public int getError1Code() { return mError1Code; }
    public String getError1Time() { return mError1Time; }
    public int getError2Code() { return mError2Code; }
    public String getError2Time() { return mError2Time; }
    public int getError3Code() { return mError3Code; }
    public String getError3Time() { return mError3Time; }
    public int getError4Code() { return mError4Code; }
    public String getError4Time() { return mError4Time; }
    public int getError5Code() { return mError5Code; }
    public String getError5Time() { return mError5Time; }
    public int[] getErrorMap() { return mErrorMap; }
}
