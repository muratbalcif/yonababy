import { Type } from 'class-transformer';
import { ArrayMaxSize, ArrayMinSize, IsArray, IsIn, IsString, MaxLength, MinLength, ValidateNested } from 'class-validator';

export class StoryReceiptDto {
  @IsIn(['app_store', 'play'])
  store!: 'app_store' | 'play';

  @IsString()
  @MinLength(1)
  @MaxLength(120)
  productId!: string;

  @IsString()
  @MinLength(1)
  @MaxLength(256)
  transactionId!: string;

  @IsString()
  @MinLength(1)
  @MaxLength(20_000)
  receipt!: string;
}

export class VerifyStoryPurchaseDto extends StoryReceiptDto {}

export class RestoreStoryPurchaseDto {
  @IsIn(['app_store', 'play'])
  store!: 'app_store' | 'play';

  @IsArray()
  @ArrayMinSize(1)
  @ArrayMaxSize(8)
  @ValidateNested({ each: true })
  @Type(() => StoryReceiptDto)
  purchases!: StoryReceiptDto[];
}
