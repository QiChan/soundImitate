import { UIAbility, Want, AbilityConstant, Context } from '@kit.AbilityKit';
import { window } from '@kit.ArkUI';
import { AppContextHolder } from './services/AppContextHolder';

export default class EntryAbility extends UIAbility {
  override onCreate(want: Want, launchParam: AbilityConstant.LaunchParam): void {
    super.onCreate(want, launchParam);
    AppContextHolder.set(this.context as Context);
  }

  override onWindowStageCreate(windowStage: window.WindowStage): void {
    windowStage.loadContent('pages/Index', (err) => {
      if (err) {
        console.error('loadContent failed: ' + JSON.stringify(err));
      }
    });
  }

  override onDestroy(): void {
    super.onDestroy();
  }
}
