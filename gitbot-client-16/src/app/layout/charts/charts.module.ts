import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {ChartsModule as Ng2Charts} from 'ng2-charts';
import {NgSelectModule} from '@ng-select/ng-select';
import {FormsModule} from '@angular/forms';
import {ChartsRoutingModule} from './charts-routing.module';
import {ChartsComponent} from './charts.component';
import {NgbModule} from '@ng-bootstrap/ng-bootstrap';
import {PageHeaderModule} from '../../shared';
import {UiSwitchModule} from 'ngx-toggle-switch';
import {TagCloudModule} from 'angular-tag-cloud-module';
import {AgWordCloudModule} from 'angular4-word-cloud';


@NgModule({
	imports: [CommonModule, Ng2Charts, ChartsRoutingModule, PageHeaderModule, NgSelectModule, FormsModule, NgbModule.forRoot(),
		UiSwitchModule, TagCloudModule, AgWordCloudModule.forRoot()],
	declarations: [ChartsComponent]
})
export class ChartsModule {
}
